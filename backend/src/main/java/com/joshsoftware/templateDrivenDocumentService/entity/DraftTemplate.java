package com.joshsoftware.templateDrivenDocumentService.entity;

import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStage;
import com.joshsoftware.templateDrivenDocumentService.enums.DraftTemplateStatus;
import com.joshsoftware.templateDrivenDocumentService.enums.VerificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

// A template on its way to going live (Template Admin LLD v2 §1.1, §2.1).
// stage and status are only set together, through moveTo, so they can never disagree
// (ck_draft_templates_stage_status). trg_draft_templates_guard refuses content changes outside
// IN_PROGRESS, any stage move the workflow doesn't allow, and any change once PUBLISHED.
// A rejected draft goes back to IN_PROGRESS with a review_comment; there is no REJECTED stage.
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "draft_templates")
public class DraftTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 64)
    private String templateId;

    @Column(length = 500)
    private String description;

    @Column(columnDefinition = "TEXT")
    private String templateHtml;

    @Column(columnDefinition = "TEXT")
    private String mappingJson;

    @Column(columnDefinition = "TEXT")
    private String contractJson;

    // Mapping builder inputs (V5). Kept on the draft only; active_templates never gets them.
    // trg_draft_templates_guard does not cover them, so they stay editable until PUBLISHED.
    @Column(columnDefinition = "TEXT")
    private String templateFieldsJson;

    @Column(columnDefinition = "TEXT")
    private String samplePayload;

    @Column(columnDefinition = "TEXT")
    private String rawMappingJson;

    @Column(columnDefinition = "TEXT")
    private String templateMetadata;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "verification_status")
    private VerificationStatus templateHtmlVerificationStatus = VerificationStatus.FAIL;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "verification_status")
    private VerificationStatus contractJsonVerificationStatus = VerificationStatus.FAIL;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "verification_status")
    private VerificationStatus mappingJsonVerificationStatus = VerificationStatus.FAIL;

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "draft_template_stage")
    private DraftTemplateStage stage = DraftTemplateStage.IN_PROGRESS;

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "draft_template_status")
    private DraftTemplateStatus status = DraftTemplateStatus.DRAFT;

    // The active version this draft was copied from, if any
    @Column(updatable = false)
    private UUID sourceTemplateVersionId;

    @Column(length = 2000)
    private String reviewComment;

    @Column(nullable = false, updatable = false, length = 100)
    private String createdBy;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(nullable = false, length = 100)
    private String updatedBy;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    @Column(length = 100)
    private String submittedBy;

    private OffsetDateTime submittedAt;

    @Column(length = 100)
    private String reviewedBy;

    private OffsetDateTime reviewedAt;

    @Column(length = 100)
    private String publishedBy;

    private OffsetDateTime publishedAt;

    @Version
    @Column(nullable = false)
    private Integer lockVersion;

    // Sets the stage and the status that goes with it
    public void moveTo(DraftTemplateStage next) {
        this.stage = Objects.requireNonNull(next, "next");
        this.status = next.status();
    }

    public boolean allPartsPass() {
        return templateHtmlVerificationStatus == VerificationStatus.PASS
                && mappingJsonVerificationStatus == VerificationStatus.PASS
                && contractJsonVerificationStatus == VerificationStatus.PASS;
    }
}
