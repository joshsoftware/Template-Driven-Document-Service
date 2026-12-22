package com.joshsoftware.templateDrivenDocumentService.service.impl;

import com.joshsoftware.templateDrivenDocumentService.constants.DocumentConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.StoredFileRef;
import com.joshsoftware.templateDrivenDocumentService.repository.DocumentJobRepository;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentCleanupService;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentJobStateService;
import com.joshsoftware.templateDrivenDocumentService.service.DocumentStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// Not @Transactional: no transaction is held across S3 calls; each markCleanedUp commits on its own
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentCleanupServiceImpl implements DocumentCleanupService {

    private final DocumentJobRepository documentJobRepository;
    private final DocumentStorageService storageService;
    private final DocumentJobStateService jobStateService;

    @Override
    public int deleteExpiredFiles() {
        long start = System.currentTimeMillis();
        int deleted = 0;
        int failed = 0;
        for (StoredFileRef file : documentJobRepository.findCleanupCandidates(DocumentConstants.CLEANUP_BATCH_SIZE)) {
            try {
                // Delete first: if the path were cleared first, a failed delete would leave an orphan nobody sees
                storageService.delete(file.getStoragePath());
                // 0 means another instance cleared it first; the file is gone either way
                jobStateService.markCleanedUp(file.getJobId(), file.getStoragePath());
                deleted++;
            } catch (RuntimeException e) {
                // The path stays, so the next run retries this job; one failure does not stop the batch
                failed++;
                log.error("[DocumentCleanupServiceImpl#deleteExpiredFiles] cleanup failed jobId={} type={}",
                        file.getJobId(), e.getClass().getName());
            }
        }
        // Logged only when something happened, so an idle sweep adds no line every minute
        if (deleted > 0 || failed > 0) {
            log.info("[DocumentCleanupServiceImpl#deleteExpiredFiles] deleted={} failed={} durationMs={}",
                    deleted, failed, System.currentTimeMillis() - start);
        }
        return deleted;
    }
}
