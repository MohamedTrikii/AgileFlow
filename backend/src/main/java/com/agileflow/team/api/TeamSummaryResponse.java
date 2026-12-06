package com.agileflow.team.api;

import com.agileflow.identity.domain.AppUser;
import com.agileflow.team.domain.Team;

/** Summary item for the Teams list view (US-03). */
public record TeamSummaryResponse(
        Long id,
        String name,
        int memberCount,
        Long projectManagerId,
        String projectManagerName,
        String productOwnerName,
        String teamLeadName,
        boolean completeLeadership) {

    public static TeamSummaryResponse from(Team team) {
        return new TeamSummaryResponse(
                team.getId(),
                team.getName(),
                team.getMembers().size(),
                team.projectManager().map(AppUser::getId).orElse(null),
                team.projectManager().map(AppUser::getFullName).orElse(null),
                team.productOwner().map(AppUser::getFullName).orElse(null),
                team.teamLead().map(AppUser::getFullName).orElse(null),
                team.hasCompleteLeadership());
    }
}
