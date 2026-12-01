package com.agileflow.identity.application;

import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.infrastructure.UserRepository;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login use case: checks the credentials and issues an access token. */
@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenIssuer tokenIssuer;
    /** Compared against when the email is unknown, so both failures take the same time. */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenIssuer tokenIssuer) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenIssuer = tokenIssuer;
        this.dummyHash = passwordEncoder.encode("agileflow-dummy-password");
    }

    /**
     * @return the authenticated user and their token
     * @throws InvalidCredentialsException for an unknown email, a wrong password or a deactivated user,
     *     with the same message in every case
     */
    @Transactional(readOnly = true)
    public Authentication login(String email, String password) {
        Optional<AppUser> user = users.findByEmail(AppUser.normalizeEmail(email));
        String hash = user.map(AppUser::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(password, hash);

        if (user.isEmpty() || !passwordMatches || !user.get().canLogIn()) {
            throw new InvalidCredentialsException();
        }
        return new Authentication(user.get(), tokenIssuer.issue(user.get()));
    }

    public record Authentication(AppUser user, TokenIssuer.IssuedToken token) {}
}
