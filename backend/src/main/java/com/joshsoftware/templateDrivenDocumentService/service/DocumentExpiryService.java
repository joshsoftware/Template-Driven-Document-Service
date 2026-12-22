package com.joshsoftware.templateDrivenDocumentService.service;

// Moves READY jobs whose download window has passed to EXPIRED. The stored PDF is not deleted here.
public interface DocumentExpiryService {

    // Marks one batch of expired READY jobs EXPIRED, each with an EXPIRE audit row; returns how many
    int markExpiredJobs();
}
