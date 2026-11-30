package com.agileflow.common.error;

/** The request conflicts with the current state, for example a duplicate key (HTTP 409). */
public class ConflictException extends RuntimeException {

    private final String field;

    public ConflictException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** The request field that caused the conflict, or {@code null}. */
    public String getField() {
        return field;
    }
}
