package com.agileflow.identity.application;

/** Login refused. One message for every cause, so the response never reveals which accounts exist. */
public class InvalidCredentialsException extends RuntimeException {

    public static final String MESSAGE = "Invalid email or password";

    public InvalidCredentialsException() {
        super(MESSAGE);
    }
}
