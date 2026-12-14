package com.joshsoftware.templateDrivenDocumentService.service;

// Deletes stored PDFs that can no longer be downloaded: those of EXPIRED and FAILED jobs.
public interface DocumentCleanupService {

    // Deletes one batch of PDFs, each with a CLEANUP audit row; returns how many were deleted
    int deleteExpiredFiles();
}
