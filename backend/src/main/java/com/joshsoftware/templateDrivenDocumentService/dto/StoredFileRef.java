package com.joshsoftware.templateDrivenDocumentService.dto;

import java.util.UUID;

// A job whose stored PDF waits for cleanup; an interface so the native query maps it by column alias
public interface StoredFileRef {

    UUID getJobId();

    String getStoragePath();
}
