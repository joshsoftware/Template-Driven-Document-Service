package com.joshsoftware.templateDrivenDocumentService.util;

import java.util.Locale;

// Emails are stored and compared in one spelling (admin_users.email is lower case, ck_admin_users_email_lower).
public final class EmailUtil {

    private EmailUtil() {
    }

    public static String normalize(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
