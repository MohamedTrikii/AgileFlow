package com.agileflow.backlog.domain;

import com.agileflow.common.error.ApiError;
import java.util.ArrayList;
import java.util.List;

/**
 * The Definition of Ready of a user story (US-13): estimated in at most 8 points, with acceptance criteria.
 * A story above 8 points is split before it is planned.
 */
public final class DefinitionOfReady {

    public static final int MAX_READY_POINTS = 8;

    private DefinitionOfReady() {}

    /** Every field that keeps a story with these values from being Ready; empty when it meets the definition. */
    public static List<ApiError.FieldError> gaps(Integer storyPoints, String acceptanceCriteria) {
        List<ApiError.FieldError> gaps = new ArrayList<>();
        if (storyPoints == null) {
            gaps.add(new ApiError.FieldError("storyPoints", "Estimate the story in story points"));
        } else if (storyPoints > MAX_READY_POINTS) {
            gaps.add(new ApiError.FieldError(
                    "storyPoints", "Split the story: at most " + MAX_READY_POINTS + " points to be Ready"));
        }
        if (acceptanceCriteria == null || acceptanceCriteria.isBlank()) {
            gaps.add(new ApiError.FieldError("acceptanceCriteria", "Write the acceptance criteria"));
        }
        return List.copyOf(gaps);
    }
}
