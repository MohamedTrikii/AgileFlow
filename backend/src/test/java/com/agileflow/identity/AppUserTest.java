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
    }
}
