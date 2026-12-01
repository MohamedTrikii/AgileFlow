package com.agileflow.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agileflow.identity.application.AuthService;
import com.agileflow.identity.application.InvalidCredentialsException;
import com.agileflow.identity.application.TokenIssuer;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.UserRepository;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String PASSWORD = "correct horse battery";

    /** Low strength: the rule under test is the same, the test just runs faster. */
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Mock
    UserRepository users;

    @Mock
    TokenIssuer tokenIssuer;

    AuthService service;
    AppUser user;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, tokenIssuer);
        user = new AppUser("mohamed@agileflow.io", encoder.encode(PASSWORD), "Mohamed Triki", SystemRole.ADMIN);
    }

    @Test
    void validCredentialsReturnUserAndToken() {
        TokenIssuer.IssuedToken token = new TokenIssuer.IssuedToken("jwt", Duration.ofHours(1));
        when(users.findByEmail("mohamed@agileflow.io")).thenReturn(Optional.of(user));
        when(tokenIssuer.issue(user)).thenReturn(token);

        AuthService.Authentication auth = service.login("mohamed@agileflow.io", PASSWORD);

        assertThat(auth.user()).isSameAs(user);
        assertThat(auth.token()).isEqualTo(token);
    }

    @Test
    void emailIsCaseInsensitive() {
        when(users.findByEmail("mohamed@agileflow.io")).thenReturn(Optional.of(user));
        when(tokenIssuer.issue(user)).thenReturn(new TokenIssuer.IssuedToken("jwt", Duration.ofHours(1)));

        assertThat(service.login("  Mohamed@AgileFlow.IO ", PASSWORD).user()).isSameAs(user);
    }

    @Test
    void wrongPasswordIsRefused() {
        when(users.findByEmail("mohamed@agileflow.io")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login("mohamed@agileflow.io", "wrong"))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage(InvalidCredentialsException.MESSAGE);
        verify(tokenIssuer, never()).issue(any());
    }

    @Test
    void unknownEmailIsRefusedWithTheSameMessage() {
        when(users.findByEmail("nobody@agileflow.io")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login("nobody@agileflow.io", PASSWORD))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage(InvalidCredentialsException.MESSAGE);
    }

    @Test
    void deactivatedUserIsRefusedEvenWithTheRightPassword() {
        user.deactivate();
        when(users.findByEmail("mohamed@agileflow.io")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login("mohamed@agileflow.io", PASSWORD))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage(InvalidCredentialsException.MESSAGE);
        verify(tokenIssuer, never()).issue(any());
    }
}
