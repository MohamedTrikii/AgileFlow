package com.agileflow.identity.domain;

/** Application-wide role of a user. Project roles (PM, PO, team lead…) are separate (US-04). */
public enum SystemRole {
    ADMIN,
    OPERATOR,
    FINANCE
}
