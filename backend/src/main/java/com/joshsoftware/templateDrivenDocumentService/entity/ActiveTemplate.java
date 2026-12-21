package com.joshsoftware.templateDrivenDocumentService.entity;

import com.joshsoftware.templateDrivenDocumentService.enums.ActiveTemplateStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * author : Siddhesh Datkhile
 **/

// One published template version (Template Admin LLD v2 §2.1). Rows are write-once
// (trg_active_templates_write_once): only status and its timestamps ever change, so every other
// column is updatable = false.
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "active_templates",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_active_templates_template_id_version",
                columnNames = {"template_id", "version"})
)
public class ActiveTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 64)
    private String templateId;

    @Column(nullable = false, updatable = false, length = 500)
    private String description;

    @Column(nullable = false, updatable = false)
    private Integer version;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "active_template_status")
    private ActiveTemplateStatus status;

    @Column(nullable = false, updatable = false, columnDefinition = "TEXT")
    private String templateHtml;

    @Column(nullable = false, updatable = false, columnDefinition = "TEXT")
    private String contractJson;

    @Column(nullable = false, updatable = false, columnDefinition = "TEXT")
    private String mappingJson;

    // The publisher. Free text on rows written before V2, a registered username after.
    @Column(updatable = false, length = 100)
    private String createdBy;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    private OffsetDateTime activatedAt;

    // Who last activated the version: the publisher at publish, then whoever activates it again
    @Column(length = 100)
    private String activatedBy;

    private OffsetDateTime deactivatedAt;

    // Who last deactivated the version
    @Column(length = 100)
    private String deactivatedBy;

    // The draft this version was published from; null only for rows written before V2
    @Column(updatable = false)
    private UUID draftId;
}
