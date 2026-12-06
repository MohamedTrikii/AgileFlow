package com.agileflow.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.identity.api.CreateUserRequest;
import com.agileflow.identity.api.UpdateUserRequest;
import com.agileflow.identity.api.UserResponse;
import com.agileflow.identity.application.UserService;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.identity.infrastructure.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Mock
    UserRepository users;

    UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(users, encoder);
    }

    @Test
    void createUserHashesPasswordAndNormalizesEmail() {
        when(users.existsByEmail("amina@agileflow.io")).thenReturn(false);
        when(users.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        UserResponse created = service.createUser(
                new CreateUserRequest(" Amina@AgileFlow.IO ", "Password123!", " Amina Kallel ", SystemRole.OPERATOR));

        assertThat(created.id()).isEqualTo(10L);
        assertThat(created.email()).isEqualTo("amina@agileflow.io");
        assertThat(created.fullName()).isEqualTo("Amina Kallel");
        assertThat(created.role()).isEqualTo(SystemRole.OPERATOR);
        assertThat(created.active()).isTrue();
    }

    @Test
    void createUserRejectsDuplicateEmailWith409() {
        when(users.existsByEmail("amina@agileflow.io")).thenReturn(true);

        assertThatThrownBy(() -> service.createUser(
                        new CreateUserRequest("Amina@AgileFlow.io", "Password123!", "Amina", SystemRole.OPERATOR)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
        verify(users, never()).save(any());
    }

    @Test
    void updateUserRejectsEmailUsedByAnotherAccount() {
        AppUser existing = new AppUser("old@agileflow.io", "hash", "Old", SystemRole.OPERATOR);
        ReflectionTestUtils.setField(existing, "id", 5L);
        when(users.findById(5L)).thenReturn(Optional.of(existing));
        when(users.existsByEmailAndIdNot("taken@agileflow.io", 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.updateUser(
                        5L, new UpdateUserRequest("taken@agileflow.io", "Old", SystemRole.FINANCE, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void updateUserRejectsTooShortOptionalPassword() {
        AppUser existing = new AppUser("amina@agileflow.io", "hash", "Amina", SystemRole.OPERATOR);
        ReflectionTestUtils.setField(existing, "id", 5L);
        when(users.findById(5L)).thenReturn(Optional.of(existing));
        when(users.existsByEmailAndIdNot("amina@agileflow.io", 5L)).thenReturn(false);

        assertThatThrownBy(() -> service.updateUser(
                        5L, new UpdateUserRequest("amina@agileflow.io", "Amina", SystemRole.ADMIN, "short")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deactivateUserRejectsSelfDeactivation() {
        AppUser admin = new AppUser("admin@agileflow.io", "hash", "Admin", SystemRole.ADMIN);
        ReflectionTestUtils.setField(admin, "id", 1L);
        when(users.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.deactivateUser(1L, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("own account");
    }

    @Test
    void getUserThrows404WhenMissing() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUser(99L)).isInstanceOf(NotFoundException.class);
    }
}
