package com.joshsoftware.templateDrivenDocumentService.util;

import java.util.Locale;

// Masks personal data before it is logged. Use it for every email in a log line.
public final class MaskingUtil {

    private static final String MASK = "***";

    private MaskingUtil() {
    }

    // "jane.doe@example.com" -> "ja***@example.com"; anything that isn't an email -> "***"
    public static String maskEmail(String email) {
        if (email == null) {
            return MASK;
        }
        int at = email.lastIndexOf('@');
        if (at < 1 || at == email.length() - 1) {
            return MASK;
        }
        String local = email.substring(0, at);
        String visible = local.length() <= 2 ? local.substring(0, 1) : local.substring(0, 2);
        return visible + MASK + email.substring(at).toLowerCase(Locale.ROOT);
    }
}
