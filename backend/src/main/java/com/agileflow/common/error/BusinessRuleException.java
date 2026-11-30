package com.agileflow.common.error;

/** A well-formed request that breaks a business rule (HTTP 400), optionally tied to a field. */
public class BusinessRuleException extends RuntimeException {

    private final String field;

    public BusinessRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** The request field that broke the rule, or {@code null}. */
    public String getField() {
        return field;
    }
}
