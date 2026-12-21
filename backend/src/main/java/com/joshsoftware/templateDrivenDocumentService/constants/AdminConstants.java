package com.joshsoftware.templateDrivenDocumentService.constants;

// Template admin (Template Admin LLD v2) constants.
public interface AdminConstants {

    // Base path of every admin endpoint; the admin interceptor runs on everything under it.
    String ADMIN_BASE_PATH = "/api/v1/admin";

    // Login and password change. Login is the only admin endpoint that needs no access token.
    String AUTH_PATH = ADMIN_BASE_PATH + "/auth";
    String LOGIN_PATH = AUTH_PATH + "/login";

    // Authorization header scheme of admin access tokens.
    String BEARER_PREFIX = "Bearer ";
    String TOKEN_TYPE = "Bearer";

    // Passwords: at least 12 characters; at most 72 UTF-8 bytes, the most BCrypt reads.
    int PASSWORD_MIN_LENGTH = 12;
    int PASSWORD_MAX_BYTES = 72;
    int BCRYPT_STRENGTH = 12;

    // Same rule as ck_admin_users_email_format; length as admin_users.email.
    String EMAIL_PATTERN = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
    int EMAIL_MAX_LENGTH = 254;

    // Request attribute holding the authenticated AdminPrincipal.
    String PRINCIPAL_ATTRIBUTE = AdminConstants.class.getName() + ".principal";

    // Same rule as active_templates / draft_templates.template_id and the generate request.
    String TEMPLATE_ID_PATTERN = "^[A-Za-z0-9]{1,64}$";

    // Same rule as ck_admin_users_username.
    String USERNAME_PATTERN = "^[A-Za-z0-9._@-]{1,100}$";

    // created_by / updated_by of users the system makes (bootstrap user admin, V2 migration).
    String BOOTSTRAP_ACTOR = "bootstrap";
    String MIGRATION_USER = "migration";

    // Largest page an admin list returns.
    int MAX_PAGE_SIZE = 100;
}
