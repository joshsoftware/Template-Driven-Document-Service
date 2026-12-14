package com.joshsoftware.templateDrivenDocumentService.scheduler;

import com.joshsoftware.templateDrivenDocumentService.constants.DocumentConstants;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentCleanupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Runs the cleanup sweep on a fixed delay, so a slow run never overlaps the next one on this instance
@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentCleanupScheduler {

    private final DocumentCleanupService documentCleanupService;

    @Scheduled(fixedDelay = DocumentConstants.CLEANUP_SWEEP_INTERVAL_MS,
            initialDelay = DocumentConstants.CLEANUP_SWEEP_INTERVAL_MS)
    public void deleteExpiredFiles() {
        try {
            documentCleanupService.deleteExpiredFiles();
        } catch (RuntimeException e) {
            // E.g. the candidate query failed; nothing was deleted, the next run retries
            log.error("[DocumentCleanupScheduler#deleteExpiredFiles] sweep failed type={}", e.getClass().getName());
        }
    }
}
