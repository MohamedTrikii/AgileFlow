package com.agileflow.common.security;

import com.agileflow.identity.application.TokenIssuer;
import com.agileflow.identity.domain.SystemRole;
import java.util.List;
import org.springframework.security.oauth2.jwt.Jwt;

/** Identity of the caller extracted from the verified JWT. */
public record AuthenticatedUser(Long userId, boolean admin) {

    public static AuthenticatedUser from(Jwt jwt) {
        Long id = Long.parseLong(jwt.getSubject());
        List<String> roles = jwt.getClaimAsStringList(TokenIssuer.CLAIM_ROLES);
        boolean isAdmin = roles != null && roles.contains(SystemRole.ADMIN.name());
        return new AuthenticatedUser(id, isAdmin);
    }
}
