package com.joshsoftware.templateDrivenDocumentService.admin;

import com.joshsoftware.templateDrivenDocumentService.engine.generator.definition.DocumentDefinitionRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Publish (Template Admin LLD v2 §4.4): an APPROVED draft becomes the next ACTIVE version.
class DraftPublishApiTest extends AdminApiTestSupport {

    @Autowired
    private DocumentDefinitionRegistry registry;

    @Test
    void approvedDraftIsNotLiveUntilPublished() throws Exception {
        String draftId = createPassingDraft(maker);
        submit(maker, draftId);
        as(checker, post(ADMIN + "/drafts/" + draftId + "/publish"), null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("INVALID_STATE_TRANSITION"));
        as(checker, post(ADMIN + "/drafts/" + draftId + "/approve"), null).andExpect(status().isOk());
        assertThat(count("SELECT count(*) FROM active_templates WHERE template_id = ?", templateId)).isZero();

        as(maker, post(ADMIN + "/drafts/" + draftId + "/publish"), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("ROLE_REQUIRED"));
        as(checker, post(ADMIN + "/drafts/" + draftId + "/publish"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stage").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.templateId").value(templateId))
                .andExpect(jsonPath("$.data.version").value(1));
        as(maker, get(ADMIN + "/drafts/" + draftId), null)
                .andExpect(jsonPath("$.data.publishedBy").value(checker))
                .andExpect(jsonPath("$.data.expectedVersion").doesNotExist());

        assertThat(registry.get(templateId, 1).version()).isEqualTo(1);
        as(checker, post(ADMIN + "/drafts/" + draftId + "/publish"), null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("INVALID_STATE_TRANSITION"));
    }

    // Copies are the next versions of the same template; several can be open at once, each takes the next free
    // version when published, and the older versions stay live
    @Test
    void copiesArePublishedAsTheNextVersions() throws Exception {
        publishNewTemplate(templateId);

        String firstId = body(as(maker2, post(ADMIN + "/drafts"), copyBody(templateId, 1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.templateId").value(templateId))
                .andExpect(jsonPath("$.data.sourceVersion.version").value(1))
                .andExpect(jsonPath("$.data.expectedVersion").value(2))
                .andExpect(jsonPath("$.data.createdBy").value(maker2))).at("/data/draftId").asString();
        String secondId = body(as(maker, post(ADMIN + "/drafts"), copyBody(templateId, 1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sourceVersion.version").value(1))
                .andExpect(jsonPath("$.data.expectedVersion").value(2))).at("/data/draftId").asString();

        submit(maker2, firstId);
        as(checker, post(ADMIN + "/drafts/" + firstId + "/approve"), comment("Looks right")).andExpect(status().isOk());
        as(checker, post(ADMIN + "/drafts/" + firstId + "/publish"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.version").value(2));

        as(maker, get(ADMIN + "/drafts/" + secondId), null).andExpect(jsonPath("$.data.expectedVersion").value(3));
        submit(maker, secondId);
        as(checker, post(ADMIN + "/drafts/" + secondId + "/approve"), null).andExpect(status().isOk());
        as(checker, post(ADMIN + "/drafts/" + secondId + "/publish"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.version").value(3));

        assertThat(registry.get(templateId, 1).version()).isEqualTo(1);
        assertThat(registry.get(templateId, 2).version()).isEqualTo(2);
        assertThat(registry.get(templateId, 3).version()).isEqualTo(3);
    }

    @Test
    void submittedDraftCanOnlyBeDiscardedAfterRejection() throws Exception {
        String draftId = createPassingDraft(maker);
        submit(maker, draftId);
        as(maker, delete(ADMIN + "/drafts/" + draftId), null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("INVALID_STATE_TRANSITION"));
        as(checker, post(ADMIN + "/drafts/" + draftId + "/reject"), comment("Start again")).andExpect(status().isOk());
        as(maker, delete(ADMIN + "/drafts/" + draftId), null).andExpect(status().isOk());
    }
}
