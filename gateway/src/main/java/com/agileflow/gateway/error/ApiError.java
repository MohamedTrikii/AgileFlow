package com.agileflow.gateway.error;

import java.time.Instant;
import java.util.List;

/** Same JSON error body as the backend's, so the frontend reads edge and API errors the same way. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {}

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, List.of());
    }
}
