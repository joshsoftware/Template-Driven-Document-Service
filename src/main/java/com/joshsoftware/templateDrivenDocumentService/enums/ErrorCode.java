package com.joshsoftware.templateDrivenDocumentService.enums;

import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.InvalidDefinitionException;
import com.joshsoftware.templateDrivenDocumentService.engine.common.exception.MappingException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.MappingGenerationException;
import com.joshsoftware.templateDrivenDocumentService.engine.config.builder.exception.UploadException;
import com.joshsoftware.templateDrivenDocumentService.engine.generator.contract.DataContractViolationException;
import com.joshsoftware.templateDrivenDocumentService.engine.generator.render.RenderException;
import com.joshsoftware.templateDrivenDocumentService.exception.AppException;
import org.springframework.http.HttpStatus;

// All errors the API can return, each with its HTTP status and a fixed message.
// Messages never contain request data.
public enum ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Request is invalid"),
    // Builder field mapping cannot be turned into mapping.json; the violation names the rule and field
    INVALID_MAPPING(HttpStatus.BAD_REQUEST, "Field mapping cannot be turned into mapping.json"),
    CONFIG_NOT_FOUND(HttpStatus.NOT_FOUND, "No active template for the template id and version"),
    PAYLOAD_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "Request body exceeds the allowed size"),
    DATA_CONTRACT_VIOLATION(HttpStatus.UNPROCESSABLE_CONTENT, "Payload does not match the data contract"),
    MAPPING_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Template mapping configuration is invalid"),
    RENDER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Document could not be rendered"),
    STORAGE_ERROR(HttpStatus.SERVICE_UNAVAILABLE, "Document storage is unavailable"),
    // Download: unknown job, or its PDF cannot be served. Expired and missing share one message on purpose.
    JOB_NOT_FOUND(HttpStatus.NOT_FOUND, "Document job not found"),
    DOCUMENT_NOT_READY(HttpStatus.CONFLICT, "Document is not ready yet"),
    DOCUMENT_FAILED(HttpStatus.CONFLICT, "Document generation failed"),
    DOCUMENT_EXPIRED(HttpStatus.GONE, "Document is no longer available"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred"),

    // Template admin (Template Admin LLD v2 §5.2)
    ADMIN_USER_REQUIRED(HttpStatus.UNAUTHORIZED, "An admin access token is required"),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "Access token is invalid, expired or revoked"),
    // Unknown email, wrong password, locked out, disabled or no password set: one answer, so emails can't be probed
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Email or password is incorrect"),
    PASSWORD_CHANGE_REQUIRED(HttpStatus.FORBIDDEN, "Password must be changed before continuing"),
    CURRENT_PASSWORD_INCORRECT(HttpStatus.BAD_REQUEST, "Current password is incorrect"),
    WEAK_PASSWORD(HttpStatus.BAD_REQUEST, "Password does not meet the password rules"),
    EMAIL_EXISTS(HttpStatus.CONFLICT, "An admin user with this email already exists"),
    ADMIN_USER_NOT_ALLOWED(HttpStatus.FORBIDDEN, "Admin user is not registered or is disabled"),
    ROLE_REQUIRED(HttpStatus.FORBIDDEN, "Admin user does not have the role for this action"),
    SELF_REVIEW(HttpStatus.FORBIDDEN, "A draft cannot be reviewed by its creator, submitter or last editor"),
    SELF_ROLE_CHANGE(HttpStatus.FORBIDDEN, "Admin users cannot change their own roles or status"),
    TEMPLATE_NOT_FOUND(HttpStatus.NOT_FOUND, "Template version not found"),
    DRAFT_NOT_FOUND(HttpStatus.NOT_FOUND, "Draft not found"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "Admin user not found"),
    DRAFT_EXISTS(HttpStatus.CONFLICT, "The template already has an open draft"),
    DRAFT_CHANGED(HttpStatus.CONFLICT, "The draft was changed by someone else"),
    USER_EXISTS(HttpStatus.CONFLICT, "An admin user with this username already exists"),
    USER_CHANGED(HttpStatus.CONFLICT, "The admin user was changed by someone else"),
    LAST_USER_ADMIN(HttpStatus.CONFLICT, "The last active user admin cannot be removed"),
    INVALID_STATE_TRANSITION(HttpStatus.CONFLICT, "Action is not allowed in the current state"),
    // Draft template parts, or builder template fields / sample payload, break a rule
    INVALID_UPLOAD(HttpStatus.BAD_REQUEST, "Uploaded content is invalid"),
    TEMPLATE_INVALID(HttpStatus.UNPROCESSABLE_CONTENT, "Template is incomplete or fails verification"),
    PREVIEW_FAILED(HttpStatus.UNPROCESSABLE_CONTENT, "Template preview could not be produced"),

    // Wrong URL, method or content type
    NOT_FOUND(HttpStatus.NOT_FOUND, "Resource not found"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "HTTP method not supported"),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content type not supported");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    ErrorCode(HttpStatus httpStatus, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }

    public String defaultMessage() {
        return defaultMessage;
    }

    // Finds the error code for an exception. Unknown exceptions give INTERNAL_ERROR.
    public static ErrorCode from(Throwable ex) {
        return switch (ex) {
            case AppException appException -> appException.getErrorCode();
            case DataContractViolationException ignored -> DATA_CONTRACT_VIOLATION;
            case MappingException ignored -> MAPPING_ERROR;
            case InvalidDefinitionException ignored -> MAPPING_ERROR;
            case RenderException ignored -> RENDER_ERROR;
            case UploadException ignored -> INVALID_UPLOAD;
            case MappingGenerationException ignored -> INVALID_MAPPING;
            default -> INTERNAL_ERROR;
        };
    }
}
