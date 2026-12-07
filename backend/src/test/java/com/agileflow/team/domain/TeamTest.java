package com.agileflow.team.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.common.error.ConflictException;
import com.agileflow.common.error.NotFoundException;
import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class TeamTest {

    private static AppUser user(long id, String email, String name) {
        AppUser user = new AppUser(email, "hash", name, SystemRole.OPERATOR);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void enforcesAtMostOnePmPoAndTeamLeadWhileAllowingMultipleDevelopers() {
        Team team = new Team("Core Platform");
        AppUser pm = user(1L, "pm@agileflow.io", "PM");
        AppUser po = user(2L, "po@agileflow.io", "PO");
        AppUser tl = user(3L, "tl@agileflow.io", "TL");
        AppUser dev1 = user(4L, "dev1@agileflow.io", "Dev 1");
        AppUser dev2 = user(5L, "dev2@agileflow.io", "Dev 2");

        team.addMember(pm, ProjectRole.PROJECT_MANAGER);
        team.addMember(po, ProjectRole.PRODUCT_OWNER);
        team.addMember(tl, ProjectRole.TEAM_LEAD);
        team.addMember(dev1, ProjectRole.DEVELOPER);
        team.addMember(dev2, ProjectRole.DEVELOPER);

        assertThat(team.projectManager()).contains(pm);
        assertThat(team.productOwner()).contains(po);
        assertThat(team.teamLead()).contains(tl);
        assertThat(team.has(dev1, ProjectRole.DEVELOPER)).isTrue();
        assertThat(team.has(dev1, ProjectRole.TEAM_LEAD)).isFalse();
        assertThat(team.hasCompleteLeadership()).isTrue();
        assertThat(team.missingRequiredRoles()).isEmpty();
    }

    @Test
    void aMemberIsAnyoneInTheTeamWhateverTheirRole() {
        Team team = new Team("Core Platform");
        team.addMember(user(1L, "dev@agileflow.io", "Dev"), ProjectRole.DEVELOPER);

        assertThat(team.isMember(1L)).isTrue();
        assertThat(team.isMember(2L)).isFalse();
        assertThat(team.isMember(null)).isFalse();
    }

    @Test
    void rejectsSecondProjectManagerProductOwnerOrTeamLead() {
        Team team = new Team("Alpha");
        team.addMember(user(1L, "pm@agileflow.io", "PM"), ProjectRole.PROJECT_MANAGER);
        team.addMember(user(2L, "po@agileflow.io", "PO"), ProjectRole.PRODUCT_OWNER);
        team.addMember(user(3L, "tl@agileflow.io", "TL"), ProjectRole.TEAM_LEAD);

        assertThatThrownBy(() -> team.addMember(user(4L, "pm2@agileflow.io", "PM2"), ProjectRole.PROJECT_MANAGER))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> team.addMember(user(5L, "po2@agileflow.io", "PO2"), ProjectRole.PRODUCT_OWNER))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> team.addMember(user(6L, "tl2@agileflow.io", "TL2"), ProjectRole.TEAM_LEAD))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsAddingSameUserTwiceOrDeactivatedUser() {
        Team team = new Team("Beta");
        AppUser dev = user(1L, "dev@agileflow.io", "Dev");
        AppUser inactive = user(2L, "gone@agileflow.io", "Gone");
        inactive.deactivate();

        team.addMember(dev, ProjectRole.DEVELOPER);

        assertThatThrownBy(() -> team.addMember(dev, ProjectRole.TEAM_LEAD))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already a member");
        assertThatThrownBy(() -> team.addMember(inactive, ProjectRole.DEVELOPER))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void changeRoleAndRemoveMemberUpdateLeadershipState() {
        Team team = new Team("Gamma");
        AppUser dev = user(1L, "dev@agileflow.io", "Dev");
        AppUser tl = user(2L, "tl@agileflow.io", "TL");
        team.addMember(dev, ProjectRole.DEVELOPER);
        team.addMember(tl, ProjectRole.TEAM_LEAD);

        assertThatThrownBy(() -> team.changeMemberRole(1L, ProjectRole.TEAM_LEAD))
                .isInstanceOf(ConflictException.class);

        team.removeMember(2L);
        team.changeMemberRole(1L, ProjectRole.TEAM_LEAD);

        assertThat(team.teamLead()).contains(dev);
        assertThat(team.has(dev, ProjectRole.TEAM_LEAD)).isTrue();
        assertThat(team.missingRequiredRoles())
                .containsExactlyInAnyOrder(ProjectRole.PROJECT_MANAGER, ProjectRole.PRODUCT_OWNER);
    }

    @Test
    void removeUnknownMemberThrowsNotFound() {
        Team team = new Team("Delta");

        assertThatThrownBy(() -> team.removeMember(99L)).isInstanceOf(NotFoundException.class);
    }
}
