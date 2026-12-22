package com.joshsoftware.templateDrivenDocumentService.admin;

import com.joshsoftware.templateDrivenDocumentService.engine.generator.definition.DocumentDefinitionRegistry;
import com.joshsoftware.templateDrivenDocumentService.exception.ConfigNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Published templates (Template Admin LLD v2 §4.5, §5): lists, versions, export, activate and deactivate.
class TemplateApiTest extends AdminApiTestSupport {

    @Autowired
    private DocumentDefinitionRegistry registry;

    @Test
    void deactivateAndActivateControlGeneration() throws Exception {
        publishNewTemplate(templateId);

        as(maker, post(ADMIN + "/templates/" + templateId + "/versions/1/deactivate"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
        as(makerChecker, post(ADMIN + "/templates/" + templateId + "/versions/1/deactivate"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("INACTIVE"))
                .andExpect(jsonPath("$.data.deactivatedBy").value(makerChecker))
                .andExpect(jsonPath("$.data.activatedBy").value(checker));
        assertThatThrownBy(() -> registry.get(templateId, 1)).isInstanceOf(ConfigNotFoundException.class);
        as(checker, post(ADMIN + "/templates/" + templateId + "/versions/1/deactivate"), null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("INVALID_STATE_TRANSITION"));

        as(checker, post(ADMIN + "/templates/" + templateId + "/versions/1/activate"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.activatedBy").value(checker))
                .andExpect(jsonPath("$.data.deactivatedBy").value(makerChecker));
        assertThat(jdbc.queryForMap("SELECT activated_by, deactivated_by FROM active_templates "
                + "WHERE template_id = ? AND version = 1", templateId))
                .containsEntry("activated_by", checker).containsEntry("deactivated_by", makerChecker);
        as(checker, post(ADMIN + "/templates/" + templateId + "/versions/1/activate"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"));
        assertThat(registry.get(templateId, 1).templateId()).isEqualTo(templateId);

        as(checker, post(ADMIN + "/templates/" + templateId + "/versions/9/activate"), null)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("TEMPLATE_NOT_FOUND"));
    }

    @Test
    void versionShowsWhoBuiltReviewedAndPublishedIt() throws Exception {
        publishNewTemplate(templateId);
        as(userAdmin, get(ADMIN + "/templates/" + templateId + "/versions/1"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.templateHtml").value(HTML))
                .andExpect(jsonPath("$.data.mapping").isMap())
                .andExpect(jsonPath("$.data.builtBy").value(maker))
                .andExpect(jsonPath("$.data.reviewedBy").value(checker))
                .andExpect(jsonPath("$.data.publishedBy").value(checker))
                .andExpect(jsonPath("$.data.activatedBy").value(checker))
                .andExpect(jsonPath("$.data.deactivatedBy").doesNotExist())
                .andExpect(jsonPath("$.data.draftId").exists());
        as(maker, get(ADMIN + "/templates/" + templateId + "/versions/abc"), null)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"));
        as(maker, get(ADMIN + "/templates/missing" + suffix), null)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("TEMPLATE_NOT_FOUND"));
    }

    @Test
    void listAndDetailShowVersionsAndTheOpenDrafts() throws Exception {
        publishNewTemplate(templateId);
        String copyId = createDraft(maker2, copyBody(templateId, 1));
        submit(maker2, copyId);
        as(checker, post(ADMIN + "/drafts/" + copyId + "/approve"), null).andExpect(status().isOk());
        as(checker, post(ADMIN + "/drafts/" + copyId + "/publish"), null).andExpect(status().isOk());
        String openId = createDraft(maker, copyBody(templateId, 2));
        String secondOpenId = createDraft(maker2, copyBody(templateId, 1));

        as(maker, get(ADMIN + "/templates/" + templateId), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.versions.length()").value(2))
                .andExpect(jsonPath("$.data.versions[0].version").value(2))
                .andExpect(jsonPath("$.data.versions[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.versions[1].status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.openDrafts.length()").value(2))
                .andExpect(jsonPath("$.data.openDrafts[0].draftId").value(openId))
                .andExpect(jsonPath("$.data.openDrafts[0].stage").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.openDrafts[1].draftId").value(secondOpenId));
        as(checker, get(ADMIN + "/templates").param("query", templateId), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].templateId").value(templateId))
                .andExpect(jsonPath("$.data.content[0].latestVersion").value(2))
                .andExpect(jsonPath("$.data.content[0].activeVersions.length()").value(2))
                .andExpect(jsonPath("$.data.content[0].openDrafts.length()").value(2))
                .andExpect(jsonPath("$.data.content[0].openDrafts[0].draftId").value(openId));
        as(checker, get(ADMIN + "/templates").param("query", templateId).param("status", "INACTIVE"), null)
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void exportZipsTheVersion() throws Exception {
        publishNewTemplate(templateId);
        byte[] zip = as(maker, get(ADMIN + "/templates/" + templateId + "/versions/1/export"), null)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(zipEntries(zip)).containsExactlyInAnyOrder("template.html", "mapping.json", "contract.json",
                "template.json");
    }

    private static List<String> zipEntries(byte[] zip) throws Exception {
        List<String> names = new ArrayList<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e = in.getNextEntry(); e != null; e = in.getNextEntry()) {
                names.add(e.getName());
            }
        }
        return names;
    }
}
