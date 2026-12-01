package com.joshsoftware.templateDrivenDocumentService.constants;

import java.time.Duration;

// Settings for generated documents.
public interface DocumentConstants {

    // How long a READY PDF can be downloaded;
    Duration DOWNLOAD_WINDOW = Duration.ofHours(24);

    // How often READY jobs past expires_at are marked EXPIRED
    long EXPIRY_SWEEP_INTERVAL_MS = 60_000L;

    // Most jobs marked EXPIRED per run; the rest are taken on the next run
    int EXPIRY_SWEEP_BATCH_SIZE = 500;
}
