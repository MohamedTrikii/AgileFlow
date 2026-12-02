package com.agileflow.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import org.junit.jupiter.api.Test;

class AppUserTest {

    @Test
    void emailIsStoredTrimmedAndLowerCase() {
        AppUser user = new AppUser("  Admin@AgileFlow.IO ", "hash", " Admin ", SystemRole.ADMIN);

        assertThat(user.getEmail()).isEqualTo("admin@agileflow.io");
        assertThat(user.getFullName()).isEqualTo("Admin");
    }

    @Test
    void newUserCanLogInUntilDeactivated() {
        AppUser user = new AppUser("a@b.io", "hash", "A", SystemRole.OPERATOR);
        assertThat(user.canLogIn()).isTrue();

        user.deactivate();

        assertThat(user.canLogIn()).isFalse();

        user.activate();

        assertThat(user.canLogIn()).isTrue();
    }

    @Test
    void isAdminReflectsSystemRole() {
        AppUser admin = new AppUser("admin@b.io", "hash", "Admin", SystemRole.ADMIN);
        AppUser operator = new AppUser("op@b.io", "hash", "Op", SystemRole.OPERATOR);

        assertThat(admin.isAdmin()).isTrue();
        assertThat(operator.isAdmin()).isFalse();
    }

    @Test
    void updateProfileNormalizesEmailAndTrimsName() {
        AppUser user = new AppUser("a@b.io", "hash", "A", SystemRole.OPERATOR);

        user.updateProfile("  New@AgileFlow.IO ", "  New Name ", SystemRole.FINANCE);

        assertThat(user.getEmail()).isEqualTo("new@agileflow.io");
        assertThat(user.getFullName()).isEqualTo("New Name");
        assertThat(user.getRole()).isEqualTo(SystemRole.FINANCE);
    }
}
