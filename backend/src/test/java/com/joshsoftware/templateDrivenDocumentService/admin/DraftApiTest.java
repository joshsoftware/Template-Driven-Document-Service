package com.joshsoftware.templateDrivenDocumentService.admin;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.ObjectNode;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Drafts: create, save, discard and read (Template Admin LLD v2 §4.3).
class DraftApiTest extends AdminApiTestSupport {

    @Test
    void createComputesTheVerificationStatuses() throws Exception {
        as(maker, post(ADMIN + "/drafts"), newDraftBody())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.data.templateId").value(templateId))
                .andExpect(jsonPath("$.data.stage").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.verification.templateHtml").value("PASS"))
                .andExpect(jsonPath("$.data.verification.mapping").value("PASS"))
                .andExpect(jsonPath("$.data.verification.contract").value("PASS"))
                .andExpect(jsonPath("$.data.expectedVersion").value(1))
                .andExpect(jsonPath("$.data.lockVersion").value(0))
                .andExpect(jsonPath("$.data.createdBy").value(maker));
    }

    // Save never blocks on failing parts: half-done work is kept, with the part marked FAIL
    @Test
    void saveKeepsFailingContentAndMarksItFail() throws Exception {
        String draftId = createPassingDraft(maker);
        as(maker, put(ADMIN + "/drafts/" + draftId), saveBody("Statement", "<html><body><script/></body></html>", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lockVersion").value(1))
                .andExpect(jsonPath("$.data.verification.templateHtml").value("FAIL"))
                .andExpect(jsonPath("$.data.issues[?(@.rule=='SCRIPT')]").exists())
                .andExpect(jsonPath("$.data.updatedBy").value(maker));
        as(maker, put(ADMIN + "/drafts/" + draftId), saveBody("x", HTML, 0))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("DRAFT_CHANGED"));
    }

    @Test
    void severalOpenDraftsPerTemplate() throws Exception {
        String first = createPassingDraft(maker);
        as(maker2, post(ADMIN + "/drafts"), newDraftBody())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.templateId").value(templateId))
                .andExpect(jsonPath("$.data.stage").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.draftId").value(org.hamcrest.Matchers.not(first)));
    }

    @Test
    void createRequestRules() throws Exception {
        ObjectNode both = newDraftBody();
        both.putObject("copyFrom").put("templateId", templateId).put("version", 1);
        as(maker, post(ADMIN + "/drafts"), both)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_UPLOAD"));

        ObjectNode arrayMapping = newDraftBody();
        arrayMapping.putArray("mapping");
        as(maker, post(ADMIN + "/drafts"), arrayMapping)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_UPLOAD"));

        ObjectNode badId = newDraftBody();
        badId.put("templateId", "bad-id");
        as(maker, post(ADMIN + "/drafts"), badId)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));

        as(maker, post(ADMIN + "/drafts"), json.createObjectNode())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));

        as(maker, post(ADMIN + "/drafts"), copyBody("missing" + suffix, 1))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("TEMPLATE_NOT_FOUND"));
    }

    @Test
    void onlyMakersWriteAndEveryoneReads() throws Exception {
        as(checker, post(ADMIN + "/drafts"), newDraftBody())
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
        as(userAdmin, post(ADMIN + "/drafts"), newDraftBody())
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));

        String draftId = createPassingDraft(maker);
        as(userAdmin, get(ADMIN + "/drafts/" + draftId), null).andExpect(status().isOk());
        as(checker, get(ADMIN + "/drafts").param("templateId", templateId), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].createdByName").value(maker))
                .andExpect(jsonPath("$.data.content[0].verification.contract").value("PASS"));
        as(checker, get(ADMIN + "/drafts").param("createdBy", maker2), null)
                .andExpect(jsonPath("$.data.content[?(@.templateId=='" + templateId + "')]").isEmpty());
    }

    @Test
    void discardDeletesTheDraft() throws Exception {
        String draftId = createPassingDraft(maker);
        as(maker2, delete(ADMIN + "/drafts/" + draftId), null).andExpect(status().isOk());
        as(maker, get(ADMIN + "/drafts/" + draftId), null)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("DRAFT_NOT_FOUND"));
        as(maker, get(ADMIN + "/drafts/not-a-uuid"), null)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("DRAFT_NOT_FOUND"));
        // The templateId is free again
        createPassingDraft(maker);
    }
}
