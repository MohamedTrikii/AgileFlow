package com.agileflow.common.error;

import java.time.Instant;
import java.util.List;

/** The JSON body of every error response. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {}
}
