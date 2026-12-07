package com.agileflow.identity.application;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.identity.api.CreateUserRequest;
import com.agileflow.identity.api.UpdateUserRequest;
import com.agileflow.identity.api.UserResponse;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.infrastructure.UserRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** User administration use cases: list, create, edit and activate/deactivate accounts (US-02). */
@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private static final String PASSWORD_LENGTH_MESSAGE = "Password must be between " + AppUser.MIN_PASSWORD_LENGTH
            + " and " + AppUser.MAX_PASSWORD_LENGTH + " characters";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** Returns every user account ordered by creation order. */
    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return users.findAllByOrderByIdAsc().stream().map(UserResponse::from).toList();
    }

    /** Returns a single user account or throws 404. */
    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return UserResponse.from(findOrThrow(id));
    }

    /** Creates a new active user with a unique email and BCrypt-hashed password. */
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String normalizedEmail = AppUser.normalizeEmail(request.email());
        if (users.existsByEmail(normalizedEmail)) {
            throw new ConflictException("email", "A user with this email already exists");
        }
        AppUser saved = users.save(new AppUser(
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.fullName(),
                request.role()));
        log.info("User created: id={} role={}", saved.getId(), saved.getRole());
        return UserResponse.from(saved);
    }

    /** Updates profile fields, system role, and optionally the password of an existing user. */
    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        AppUser user = findOrThrow(id);
        String normalizedEmail = AppUser.normalizeEmail(request.email());
        if (users.existsByEmailAndIdNot(normalizedEmail, id)) {
            throw new ConflictException("email", "A user with this email already exists");
        }
        user.updateProfile(normalizedEmail, request.fullName(), request.role());
        if (request.password() != null && !request.password().isBlank()) {
            validatePasswordLength(request.password());
            user.changePasswordHash(passwordEncoder.encode(request.password()));
        }
        AppUser saved = users.save(user);
        log.info("User updated: id={} role={}", saved.getId(), saved.getRole());
        return UserResponse.from(saved);
    }

    /** Deactivates a user so they can no longer sign in while preserving project history. */
    @Transactional
    public UserResponse deactivateUser(Long id, Long actorUserId) {
        AppUser user = findOrThrow(id);
        if (id.equals(actorUserId)) {
            throw new ConflictException(null, "You cannot deactivate your own account");
        }
        user.deactivate();
        AppUser saved = users.save(user);
        log.info("User deactivated: id={}", saved.getId());
        return UserResponse.from(saved);
    }

    /** Reactivates a previously deactivated user account. */
    @Transactional
    public UserResponse activateUser(Long id) {
        AppUser user = findOrThrow(id);
        user.activate();
        AppUser saved = users.save(user);
        log.info("User activated: id={}", saved.getId());
        return UserResponse.from(saved);
    }

    /** Lookup helper for other domain features (such as team membership) without exposing the repository. */
    @Transactional(readOnly = true)
    public AppUser requireUser(Long id) {
        return findOrThrow(id);
    }

    /** Active users sorted by name, used when assigning members to a team. */
    @Transactional(readOnly = true)
    public List<AppUser> listActiveUsers() {
        return users.findAllByActiveTrueOrderByFullNameAsc();
    }

    private AppUser findOrThrow(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }

    private static void validatePasswordLength(String password) {
        if (password.length() < AppUser.MIN_PASSWORD_LENGTH || password.length() > AppUser.MAX_PASSWORD_LENGTH) {
            throw new BusinessRuleException(
                    "password", PASSWORD_LENGTH_MESSAGE);
        }
    }
}
