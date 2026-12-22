package com.joshsoftware.templateDrivenDocumentService.service;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

import java.util.UUID;

// State changes of a document job. Each one commits together with its audit row.
public interface DocumentJobStateService {

    // Job READY with the stored PDF's key and expires_at; audit GENERATE SUCCESS
    void markReady(UUID jobId, String channel, String storagePath);

    // Job FAILED with the error code and the stored PDF's key (null if none); audit GENERATE FAILURE
    void markFailed(UUID jobId, String channel, String storagePath, ErrorCode errorCode);

    // Clears the deleted PDF's path; audit CLEANUP SUCCESS only when this call cleared it. Returns rows updated.
    int markCleanedUp(UUID jobId, String storagePath);
}
