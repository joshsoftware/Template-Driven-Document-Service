package com.joshsoftware.templateDrivenDocumentService.service;

import com.joshsoftware.templateDrivenDocumentService.enums.ErrorCode;

import java.util.UUID;

// Final state changes of a document job. Each one commits together with its GENERATE audit row.
public interface DocumentJobStateService {

    // Job READY with the stored PDF's key and expires_at; audit GENERATE SUCCESS
    void markReady(UUID jobId, String channel, String storagePath);

    // Job FAILED with the error code and the stored PDF's key (null if none); audit GENERATE FAILURE
    void markFailed(UUID jobId, String channel, String storagePath, ErrorCode errorCode);
}
