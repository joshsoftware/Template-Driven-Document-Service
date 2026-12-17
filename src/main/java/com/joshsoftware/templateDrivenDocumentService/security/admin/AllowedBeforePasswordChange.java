package com.joshsoftware.templateDrivenDocumentService.security.admin;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// An admin endpoint a user may call while they still must change the password a user admin set
// (GET /me, POST /auth/change-password). Every other admin endpoint returns 403 PASSWORD_CHANGE_REQUIRED.
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AllowedBeforePasswordChange {
}
