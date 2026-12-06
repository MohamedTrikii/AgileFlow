package com.agileflow.common.error;

/** The caller is authenticated but not permitted to perform this operation (HTTP 403). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
