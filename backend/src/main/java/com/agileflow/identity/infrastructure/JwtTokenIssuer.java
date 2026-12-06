package com.agileflow.identity.infrastructure;

import com.agileflow.identity.application.TokenIssuer;
import com.agileflow.identity.domain.AppUser;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Component;

/** HS256 JWT: {@code sub} = user id, plus {@code email} and {@code roles}. */
@Component
public class JwtTokenIssuer implements TokenIssuer {

    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLES = "roles";

    private final JwtProperties properties;
    private final MACSigner signer;
    private final Clock clock;

    public JwtTokenIssuer(JwtProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        try {
            this.signer = new MACSigner(properties.secret().getBytes(StandardCharsets.UTF_8));
        } catch (JOSEException e) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes", e);
        }
    }

    @Override
    public IssuedToken issue(AppUser user) {
        Instant now = clock.instant();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(properties.issuer())
                .subject(String.valueOf(user.getId()))
                .claim(CLAIM_EMAIL, user.getEmail())
                .claim(CLAIM_ROLES, List.of(user.getRole().name()))
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(properties.expiration())))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(signer);
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not sign the access token", e);
        }
        return new IssuedToken(jwt.serialize(), properties.expiration());
    }
}
