package com.agileflow.backlog.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.agileflow.common.error.ApiError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Definition of Ready of a user story (US-13). */
class DefinitionOfReadyTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 5, 8})
    void aStoryOfAtMostEightPointsWithCriteriaIsReady(int points) {
        assertThat(DefinitionOfReady.gaps(points, "Given… when… then…")).isEmpty();
    }

    @Test
    void namesBothGapsAtOnce() {
        assertThat(DefinitionOfReady.gaps(null, "  "))
                .extracting(ApiError.FieldError::field)
                .containsExactly("storyPoints", "acceptanceCriteria");
    }

    @Test
    void aStoryOfThirteenPointsMustBeSplitFirst() {
        assertThat(DefinitionOfReady.gaps(13, "Given…"))
                .singleElement()
                .satisfies(gap -> {
                    assertThat(gap.field()).isEqualTo("storyPoints");
                    assertThat(gap.message()).isEqualTo("Split the story: at most 8 points to be Ready");
                });
    }
}
