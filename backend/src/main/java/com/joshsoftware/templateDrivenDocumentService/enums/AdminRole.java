package com.joshsoftware.templateDrivenDocumentService.enums;

// Role of an admin user (admin_user_roles.role, type admin_role). Names match the database values.
public enum AdminRole {

    // Creates, copies, saves, discards and submits drafts.
    MAKER,

    // Approves, rejects and publishes drafts; activates and deactivates active versions.
    CHECKER,

    // Manages admin users and their roles. Grants no template actions.
    USER_ADMIN
}
