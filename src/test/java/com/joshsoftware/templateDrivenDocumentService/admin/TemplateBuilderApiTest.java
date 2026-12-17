package com.joshsoftware.templateDrivenDocumentService.admin;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.ObjectNode;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Builder checks with no draft (steps 2 and 3): open to any ACTIVE admin user.
class TemplateBuilderApiTest extends AdminApiTestSupport {

    @Test
    void checkHtmlReportsHtmlRules() throws Exception {
        as(maker, post(ADMIN + "/builder/check-html"),
                json.createObjectNode().put("templateHtml", "<html><body><script/></body></html>"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pass").value(false))
                .andExpect(jsonPath("$.data.issues[0].rule").value("SCRIPT"));
        as(userAdmin, post(ADMIN + "/builder/check-html"), json.createObjectNode().put("templateHtml", HTML))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pass").value(true));
    }

    @Test
    void mappingPreviewRunsTheMappingOnTheSamplePayload() throws Exception {
        ObjectNode preview = json.createObjectNode();
        preview.set("mapping", MAPPING);
        preview.set("payload", PAYLOAD);
        as(checker, post(ADMIN + "/builder/mapping-preview"), preview)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mapped").isMap());

        ObjectNode broken = json.createObjectNode();
        broken.putObject("mapping").putObject("transform").put("a", "A..");
        broken.set("payload", PAYLOAD);
        as(checker, post(ADMIN + "/builder/mapping-preview"), broken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mapped").doesNotExist())
                .andExpect(jsonPath("$.data.issues[0].rule").value("INVALID_MAPPING"));

        ObjectNode notObject = json.createObjectNode();
        notObject.putArray("mapping");
        notObject.set("payload", PAYLOAD);
        as(checker, post(ADMIN + "/builder/mapping-preview"), notObject)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_UPLOAD"));
    }
}
