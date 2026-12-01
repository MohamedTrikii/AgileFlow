package com.agileflow.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.identity.application.TokenIssuer;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.JwtProperties;
import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtTokenIssuerTest {

    private static final String SECRET = "unit-test-secret-of-at-least-32-bytes!!";
    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    private final JwtTokenIssuer issuer = new JwtTokenIssuer(
            new JwtProperties(SECRET, Duration.ofMinutes(30), null), Clock.fixed(NOW, ZoneOffset.UTC));

    private static AppUser user() {
        AppUser user = new AppUser("amina@agileflow.io", "hash", "Amina Kallel", SystemRole.FINANCE);
        ReflectionTestUtils.setField(user, "id", 42L);
        return user;
    }

    @Test
    void tokenHoldsUserIdEmailRolesIssuerAndExpiry() throws Exception {
        TokenIssuer.IssuedToken token = issuer.issue(user());

        SignedJWT jwt = SignedJWT.parse(token.value());
        JWTClaimsSet claims = jwt.getJWTClaimsSet();
        assertThat(jwt.getHeader().getAlgorithm()).isEqualTo(JWSAlgorithm.HS256);
        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.getStringClaim("email")).isEqualTo("amina@agileflow.io");
        assertThat(claims.getStringListClaim("roles")).isEqualTo(List.of("FINANCE"));
        assertThat(claims.getIssuer()).isEqualTo("agileflow");
        assertThat(claims.getIssueTime().toInstant()).isEqualTo(NOW);
        assertThat(claims.getExpirationTime().toInstant()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
        assertThat(token.lifetime()).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    void tokenIsSignedWithTheConfiguredSecret() throws Exception {
        SignedJWT jwt = SignedJWT.parse(issuer.issue(user()).value());

        assertThat(jwt.verify(new MACVerifier(SECRET.getBytes(StandardCharsets.UTF_8)))).isTrue();
        assertThat(jwt.verify(new MACVerifier("another-secret-of-at-least-32-bytes!!!".getBytes(StandardCharsets.UTF_8))))
                .isFalse();
    }

    @Test
    void tokenNeverContainsThePasswordHash() throws Exception {
        JWTClaimsSet claims = SignedJWT.parse(issuer.issue(user()).value()).getJWTClaimsSet();

        assertThat(claims.toString()).doesNotContain("hash");
    }

    @Test
    void secretShorterThan32BytesIsRejectedAtStartUp() {
        assertThatThrownBy(() -> new JwtTokenIssuer(new JwtProperties("too-short", null, null), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }
}
