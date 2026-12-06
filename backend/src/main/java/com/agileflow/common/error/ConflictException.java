package com.agileflow.common.error;

import java.util.List;

/** The request conflicts with the current state, for example a duplicate key (HTTP 409). */
public class ConflictException extends RuntimeException {

    private final transient List<ApiError.FieldError> fieldErrors;

    /** A conflict on one request field, or on none when {@code field} is {@code null}. */
    public ConflictException(String field, String message) {
        this(message, field == null ? List.of() : List.of(new ApiError.FieldError(field, message)));
    }

    /** A conflict on several fields at once, each with its own message. */
    public ConflictException(String message, List<ApiError.FieldError> fieldErrors) {
        super(message);
        this.fieldErrors = List.copyOf(fieldErrors);
    }

    /** The fields that caused the conflict; empty when it is not about a field. */
    public List<ApiError.FieldError> getFieldErrors() {
        return fieldErrors;
    }
}
