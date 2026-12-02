package com.agileflow.team.api;

import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;
import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.TeamMember;

/** Representation of a user membership inside a team (US-04). */
public record TeamMemberResponse(
        Long id,
        Long userId,
        String fullName,
        String email,
        SystemRole systemRole,
        ProjectRole projectRole,
        boolean active) {

    public static TeamMemberResponse from(TeamMember member) {
        AppUser user = member.getUser();
        return new TeamMemberResponse(
                member.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                member.getProjectRole(),
                user.isActive());
    }
}
