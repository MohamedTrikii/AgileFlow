package com.agileflow.identity.application;

import com.agileflow.identity.domain.AppUser;
import java.time.Duration;

/** Issues access tokens. The login use case depends on this contract, not on a JWT library. */
public interface TokenIssuer {

    IssuedToken issue(AppUser user);

    record IssuedToken(String value, Duration lifetime) {}
}
