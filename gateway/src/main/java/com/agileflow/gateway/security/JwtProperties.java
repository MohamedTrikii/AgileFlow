package com.agileflow.gateway.security;

import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code agileflow.security.jwt.*}: the backend's signing secret and issuer, used to check tokens. */
@ConfigurationProperties(prefix = "agileflow.security.jwt")
public record JwtProperties(String secret, String issuer) {

    static final int MIN_SECRET_BYTES = 32;
    static final String DEFAULT_ISSUER = "agileflow";

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET must be set and at least " + MIN_SECRET_BYTES + " bytes");
        }
        issuer = issuer == null || issuer.isBlank() ? DEFAULT_ISSUER : issuer;
    }
}
