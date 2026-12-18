package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.entity.DraftTemplate;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

// Drafts in the review workflow. Lists are filtered with DraftTemplateSpecifications.
public interface DraftTemplateRepository extends JpaRepository<DraftTemplate, UUID>,
        JpaSpecificationExecutor<DraftTemplate> {

    // Row lock for every workflow step, so concurrent save / submit / review / publish run one after the other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DraftTemplate d where d.id = :id")
    Optional<DraftTemplate> lockById(@Param("id") UUID id);
}
