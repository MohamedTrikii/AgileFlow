package com.agileflow.common.security;

import com.agileflow.identity.infrastructure.JwtTokenIssuer;
import java.util.List;
import org.springframework.security.oauth2.jwt.Jwt;

/** Identity of the caller extracted from the verified JWT. */
public record AuthenticatedUser(Long userId, boolean admin) {

    public static AuthenticatedUser from(Jwt jwt) {
        Long id = Long.parseLong(jwt.getSubject());
        List<String> roles = jwt.getClaimAsStringList(JwtTokenIssuer.CLAIM_ROLES);
        boolean isAdmin = roles != null && roles.contains("ADMIN");
        return new AuthenticatedUser(id, isAdmin);
    }
}
