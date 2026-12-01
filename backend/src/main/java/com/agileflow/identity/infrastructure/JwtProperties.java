package com.agileflow.identity.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code agileflow.security.jwt.*}: secret from {@code JWT_SECRET}, lifetime from {@code JWT_EXPIRATION}. */
@ConfigurationProperties(prefix = "agileflow.security.jwt")
public record JwtProperties(String secret, Duration expiration, String issuer) {

    public static final String DEFAULT_ISSUER = "agileflow";

    public JwtProperties {
        expiration = expiration == null ? Duration.ofHours(1) : expiration;
        issuer = issuer == null || issuer.isBlank() ? DEFAULT_ISSUER : issuer;
    }
}
