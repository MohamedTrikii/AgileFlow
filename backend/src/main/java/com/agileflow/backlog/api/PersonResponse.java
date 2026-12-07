package com.agileflow.backlog.api;

import com.agileflow.identity.domain.AppUser;
import io.swagger.v3.oas.annotations.media.Schema;

/** A team member as the backlog shows them: an assignee, a backup, or someone who may be given work (US-19). */
@Schema(name = "Person")
public record PersonResponse(@Schema(example = "7") Long id, @Schema(example = "Karim Dev") String fullName) {

    /** The person, or {@code null} for nobody. */
    public static PersonResponse from(AppUser user) {
        return user == null ? null : new PersonResponse(user.getId(), user.getFullName());
    }
}
