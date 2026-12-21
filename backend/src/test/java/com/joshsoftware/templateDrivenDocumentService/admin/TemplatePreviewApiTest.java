package com.joshsoftware.templateDrivenDocumentService.admin;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import tools.jackson.databind.node.ObjectNode;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Preview (PDF) and dry-run of drafts and published versions from a sample payload.
class TemplatePreviewApiTest extends AdminApiTestSupport {

    @Test
    void draftDryRunAndPreview() throws Exception {
        String draftId = createPassingDraft(maker);
        as(maker, post(ADMIN + "/drafts/" + draftId + "/dry-run"), payload())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mapped").isMap())
                .andExpect(jsonPath("$.data.violations.length()").value(0));
        as(checker, post(ADMIN + "/drafts/" + draftId + "/preview"), payload())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        as(userAdmin, post(ADMIN + "/drafts/" + draftId + "/preview"), payload())
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
        // Dry-run is open to every admin
        as(userAdmin, post(ADMIN + "/drafts/" + draftId + "/dry-run"), payload())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.violations.length()").value(0));
    }

    // Unsafe HTML is never rendered, but a dry-run never renders, so it still runs
    @Test
    void draftWithFailingHtmlIsDryRunButNotPreviewed() throws Exception {
        ObjectNode unsafe = newDraftBody();
        unsafe.put("templateHtml", "<html><body><script>alert(1)</script></body></html>");
        String draftId = createDraft(maker, unsafe);
        as(maker, post(ADMIN + "/drafts/" + draftId + "/preview"), payload())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("PREVIEW_FAILED"));
        as(maker, post(ADMIN + "/drafts/" + draftId + "/dry-run"), payload())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mapped").isMap())
                .andExpect(jsonPath("$.data.violations.length()").value(0));
    }

    @Test
    void draftWithoutHtmlIsDryRun() throws Exception {
        ObjectNode noHtml = newDraftBody();
        noHtml.remove("templateHtml");
        String draftId = createDraft(maker, noHtml);
        as(maker, post(ADMIN + "/drafts/" + draftId + "/dry-run"), payload())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.violations.length()").value(0));
    }

    // Dry-run still needs the parts it runs
    @Test
    void draftWithFailingMappingIsNotDryRun() throws Exception {
        ObjectNode noMapping = newDraftBody();
        noMapping.remove("mapping");
        String draftId = createDraft(maker, noMapping);
        as(maker, post(ADMIN + "/drafts/" + draftId + "/dry-run"), payload())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("PREVIEW_FAILED"));
    }

    @Test
    void versionDryRunListsContractViolations() throws Exception {
        publishNewTemplate(templateId);
        ObjectNode body = json.createObjectNode();
        body.putObject("payload").put("unrelated", 1);
        as(userAdmin, post(ADMIN + "/templates/" + templateId + "/versions/1/dry-run"), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.violations.length()").isNumber())
                .andExpect(jsonPath("$.data.violations[0].field").exists());
        as(userAdmin, post(ADMIN + "/templates/" + templateId + "/versions/1/preview"), payload())
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
        as(maker, post(ADMIN + "/templates/" + templateId + "/versions/1/preview"), payload())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        as(checker, post(ADMIN + "/templates/" + templateId + "/versions/1/preview"), body)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("DATA_CONTRACT_VIOLATION"));
    }
}
