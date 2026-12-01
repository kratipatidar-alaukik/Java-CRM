package com.crm.backend.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Base application exception carrying an HTTP status and optional field-level errors.
 */
@Getter
public class CrmException extends RuntimeException {

    private final HttpStatus status;
    private final Map<String, String> errors;

    public CrmException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public CrmException(HttpStatus status, String message, Map<String, String> errors) {
        super(message);
        this.status = status;
        this.errors = errors;
    }

    public static CrmException notFound(String message) {
        return new CrmException(HttpStatus.NOT_FOUND, message);
    }

    public static CrmException badRequest(String message) {
        return new CrmException(HttpStatus.BAD_REQUEST, message);
    }

    public static CrmException conflict(String message) {
        return new CrmException(HttpStatus.CONFLICT, message);
    }

    public static CrmException forbidden(String message) {
        return new CrmException(HttpStatus.FORBIDDEN, message);
    }

    public static CrmException unauthorized(String message) {
        return new CrmException(HttpStatus.UNAUTHORIZED, message);
    }
}