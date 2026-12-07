package com.agileflow.identity.application;

import com.agileflow.identity.domain.AppUser;
import java.time.Duration;

/** Issues access tokens. The login use case depends on this contract, not on a JWT library. */
public interface TokenIssuer {

    /** Claim that carries the user's system roles; the API reads it to grant {@code ROLE_*} authorities. */
    String CLAIM_ROLES = "roles";

    IssuedToken issue(AppUser user);

    record IssuedToken(String value, Duration lifetime) {}
}
