package com.joshsoftware.templateDrivenDocumentService.constants;

import java.time.Duration;

// Settings for generated documents.
public interface DocumentConstants {

    // How long a READY PDF can be downloaded;
    Duration DOWNLOAD_WINDOW = Duration.ofHours(24);
}
