package com.agileflow.team.api;

import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import java.util.List;

/** Detailed team view including members and leadership completeness (US-03, US-04). */
public record TeamDetailResponse(
        Long id,
        String name,
        List<TeamMemberResponse> members,
        boolean completeLeadership,
        List<ProjectRole> missingRequiredRoles) {

    public static TeamDetailResponse from(Team team) {
        List<TeamMemberResponse> memberDtos =
                team.getMembers().stream().map(TeamMemberResponse::from).toList();
        return new TeamDetailResponse(
                team.getId(),
                team.getName(),
                memberDtos,
                team.hasCompleteLeadership(),
                team.missingRequiredRoles());
    }
}
