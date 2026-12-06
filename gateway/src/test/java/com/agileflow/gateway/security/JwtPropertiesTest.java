package com.agileflow.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

    private static final String SECRET_32 = "0123456789abcdef0123456789abcdef";

    @Test
    void refusesAMissingSecret() {
        assertThatThrownBy(() -> new JwtProperties(null, "agileflow"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void refusesASecretShorterThan32Bytes() {
        assertThatThrownBy(() -> new JwtProperties(SECRET_32.substring(1), "agileflow"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void defaultsTheIssuer() {
        assertThat(new JwtProperties(SECRET_32, " ").issuer()).isEqualTo("agileflow");
    }
}
