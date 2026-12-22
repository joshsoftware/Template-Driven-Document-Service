package com.joshsoftware.templateDrivenDocumentService.enums;

// Result of the server-side checks for one part of a draft (type verification_status).
// Names match the database values.
public enum VerificationStatus {
    PASS,
    FAIL;

    public static VerificationStatus of(boolean pass) {
        return pass ? PASS : FAIL;
    }
}
