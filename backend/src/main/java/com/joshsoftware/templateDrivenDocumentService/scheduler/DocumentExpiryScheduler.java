package com.joshsoftware.templateDrivenDocumentService.scheduler;

import com.joshsoftware.templateDrivenDocumentService.constants.DocumentConstants;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentExpiryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Runs the expiry sweep on a fixed delay, so a slow run never overlaps the next one on this instance
@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentExpiryScheduler {

    private final DocumentExpiryService documentExpiryService;

    @Scheduled(fixedDelay = DocumentConstants.EXPIRY_SWEEP_INTERVAL_MS,
            initialDelay = DocumentConstants.EXPIRY_SWEEP_INTERVAL_MS)
    public void markExpiredJobs() {
        try {
            documentExpiryService.markExpiredJobs();
        } catch (RuntimeException e) {
            // Nothing was marked (the batch rolled back); the next run retries
            log.error("[DocumentExpiryScheduler#markExpiredJobs] sweep failed type={}", e.getClass().getName());
        }
    }
}
