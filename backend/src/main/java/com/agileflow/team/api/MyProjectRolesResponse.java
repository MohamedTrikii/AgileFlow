package com.agileflow.team.api;

import com.agileflow.team.domain.ProjectRole;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** The project roles of the signed-in user, across all their teams (US-06). */
@Schema(name = "MyProjectRoles")
public record MyProjectRolesResponse(
        @ArraySchema(schema = @Schema(example = "PROJECT_MANAGER"),
                arraySchema = @Schema(description = "Distinct roles held in any team, sorted; empty when in no team"))
        List<ProjectRole> projectRoles) {}
