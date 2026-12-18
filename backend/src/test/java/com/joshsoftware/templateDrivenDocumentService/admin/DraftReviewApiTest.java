package com.joshsoftware.templateDrivenDocumentService.admin;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.ObjectNode;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Submit, approve and reject with maker-checker (Template Admin LLD v2 §1.4, §4.4).
class DraftReviewApiTest extends AdminApiTestSupport {

    @Test
    void rejectFixAndApprove() throws Exception {
        String draftId = createPassingDraft(maker);
        submit(maker, draftId);
        // Content is frozen while in review
        as(maker, put(ADMIN + "/drafts/" + draftId), saveBody("Changed", HTML, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INVALID_STATE_TRANSITION"));

        as(checker, post(ADMIN + "/drafts/" + draftId + "/reject"), json.createObjectNode())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        as(checker, post(ADMIN + "/drafts/" + draftId + "/reject"), comment("Closing balance is wrong"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stage").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.reviewComment").value("Closing balance is wrong"))
                .andExpect(jsonPath("$.data.reviewedBy").value(checker));

        int lockVersion = body(as(maker, put(ADMIN + "/drafts/" + draftId), saveBody("Statement fixed", HTML, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stage").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.reviewComment").value("Closing balance is wrong")))
                .at("/data/lockVersion").asInt();
        submit(maker, draftId, lockVersion);

        as(checker, post(ADMIN + "/drafts/" + draftId + "/approve"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stage").value("APPROVED"))
                .andExpect(jsonPath("$.data.status").value("SAVED"))
                .andExpect(jsonPath("$.data.reviewComment").doesNotExist());
        as(checker, post(ADMIN + "/drafts/" + draftId + "/reject"), comment("Too late"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("INVALID_STATE_TRANSITION"));
    }

    @Test
    void onlyCheckersReview() throws Exception {
        String draftId = createPassingDraft(maker);
        submit(maker, draftId);
        as(maker2, post(ADMIN + "/drafts/" + draftId + "/approve"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
        as(checker, post(ADMIN + "/drafts/" + draftId + "/submit"), lockVersion(1))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
    }

    @Test
    void creatorSubmitterAndLastEditorCannotReview() throws Exception {
        // Created and submitted by a user who also holds CHECKER
        String own = createPassingDraft(makerChecker);
        submit(makerChecker, own);
        as(makerChecker, post(ADMIN + "/drafts/" + own + "/approve"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("SELF_REVIEW"));
        as(makerChecker, post(ADMIN + "/drafts/" + own + "/reject"), comment("no"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("SELF_REVIEW"));
        as(makerChecker, get(ADMIN + "/drafts/" + own), null).andExpect(jsonPath("$.data.canReview").value(false));
        as(checker, get(ADMIN + "/drafts/" + own), null).andExpect(jsonPath("$.data.canReview").value(true));
        as(checker, post(ADMIN + "/drafts/" + own + "/reject"), comment("Fix the footer")).andExpect(status().isOk());

        // Created by maker, last saved by makerChecker: makerChecker still can't review it
        String edited = createDraft(maker, newDraftBody("other" + suffix));
        as(makerChecker, put(ADMIN + "/drafts/" + edited), saveBody("Edited", HTML, 0)).andExpect(status().isOk());
        submit(maker, edited, 1);
        as(makerChecker, post(ADMIN + "/drafts/" + edited + "/approve"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("SELF_REVIEW"));
        as(checker, post(ADMIN + "/drafts/" + edited + "/approve"), null).andExpect(status().isOk());
    }

    @Test
    void failingOrIncompleteDraftCannotBeSubmitted() throws Exception {
        ObjectNode unsafe = newDraftBody();
        unsafe.put("templateHtml", "<html><body><script>alert(1)</script></body></html>");
        unsafe.remove("description");
        String draftId = body(as(maker, post(ADMIN + "/drafts"), unsafe)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.verification.templateHtml").value("FAIL"))
                .andExpect(jsonPath("$.data.verification.contract").value("PASS")))
                .at("/data/draftId").asString();

        as(maker, post(ADMIN + "/drafts/" + draftId + "/submit"), lockVersion(0))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("TEMPLATE_INVALID"))
                .andExpect(jsonPath("$.issues[?(@.rule=='SCRIPT')]").exists())
                .andExpect(jsonPath("$.issues[?(@.rule=='DESCRIPTION_MISSING')]").exists());
        as(maker, get(ADMIN + "/drafts/" + draftId), null).andExpect(jsonPath("$.data.stage").value("IN_PROGRESS"));
        as(maker, post(ADMIN + "/drafts/" + draftId + "/submit"), lockVersion(3))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("DRAFT_CHANGED"));
    }
}
