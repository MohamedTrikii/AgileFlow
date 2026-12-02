package com.agileflow.team.api;

import com.agileflow.identity.domain.AppUser;
import com.agileflow.identity.domain.SystemRole;

/** Lightweight user option returned to team managers when adding members (US-04). */
public record MemberCandidateResponse(Long id, String fullName, String email, SystemRole role) {

    public static MemberCandidateResponse from(AppUser user) {
        return new MemberCandidateResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
