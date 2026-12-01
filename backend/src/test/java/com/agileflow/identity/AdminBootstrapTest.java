package com.agileflow.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agileflow.identity.application.AdminBootstrap;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Mock
    UserRepository users;

    @Test
    void createsTheFirstAdminWithAHashedPasswordWhenNoUserExists() {
        when(users.count()).thenReturn(0L);

        new AdminBootstrap(users, encoder, "Admin@AgileFlow.io", "s3cret-pass").run(new DefaultApplicationArguments());

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@agileflow.io");
        assertThat(saved.getValue().getRole()).isEqualTo(SystemRole.ADMIN);
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("s3cret-pass");
        assertThat(encoder.matches("s3cret-pass", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void doesNothingWhenUsersAlreadyExist() {
        when(users.count()).thenReturn(3L);

        new AdminBootstrap(users, encoder, "admin@agileflow.io", "s3cret-pass").run(new DefaultApplicationArguments());

        verify(users, never()).save(any());
    }

    @Test
    void doesNothingWithoutConfiguredCredentials() {
        when(users.count()).thenReturn(0L);

        new AdminBootstrap(users, encoder, "", "").run(new DefaultApplicationArguments());

        verify(users, never()).save(any());
    }
}
