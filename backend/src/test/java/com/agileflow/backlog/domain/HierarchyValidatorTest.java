package com.agileflow.backlog.domain;

import static com.agileflow.backlog.domain.WorkItemType.EPIC;
import static com.agileflow.backlog.domain.WorkItemType.FEATURE;
import static com.agileflow.backlog.domain.WorkItemType.TASK;
import static com.agileflow.backlog.domain.WorkItemType.USER_STORY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class HierarchyValidatorTest {

    // --- 1: the four allowed placements ---

    static Stream<Arguments> allowed() {
        return Stream.of(
                Arguments.of(EPIC, null),
                Arguments.of(FEATURE, EPIC),
                Arguments.of(USER_STORY, FEATURE),
                Arguments.of(TASK, USER_STORY));
    }

    @ParameterizedTest(name = "{0} under {1} is accepted")
    @MethodSource("allowed")
    void acceptsTheAllowedParent(WorkItemType child, WorkItemType parent) {
        assertThatCode(() -> HierarchyValidator.checkParent(child, parent)).doesNotThrowAnyException();
    }

    // --- 6: every other combination (16 of the 20) is refused ---

    static Stream<Arguments> refused() {
        List<WorkItemType> parents = new ArrayList<>(Arrays.asList(WorkItemType.values()));
        parents.add(null);
        return Arrays.stream(WorkItemType.values())
                .flatMap(child -> parents.stream()
                        .filter(parent -> !child.canBePlacedUnder(parent))
                        .map(parent -> Arguments.of(child, parent)));
    }

    @ParameterizedTest(name = "{0} under {1} is refused")
    @MethodSource("refused")
    void refusesEveryOtherParent(WorkItemType child, WorkItemType parent) {
        assertThatThrownBy(() -> HierarchyValidator.checkParent(child, parent))
                .isInstanceOf(HierarchyViolationException.class)
                .satisfies(ex -> assertThat(((HierarchyViolationException) ex).getField()).isEqualTo("parentId"));
    }

    @Test
    void coversAllTwentyCombinations() {
        assertThat(allowed().count() + refused().count()).isEqualTo(20);
    }

    // --- 2-5: clear messages ---

    @Test
    void noEpicInAnEpic() {
        assertThatThrownBy(() -> HierarchyValidator.checkParent(EPIC, EPIC))
                .hasMessage("An epic cannot have a parent: it sits directly in the project backlog");
    }

    @Test
    void noFeatureInAFeature() {
        assertThatThrownBy(() -> HierarchyValidator.checkParent(FEATURE, FEATURE))
                .hasMessage("A feature must be placed under an epic, not under a feature");
    }

    @Test
    void namesTheExpectedParentWhenItIsMissing() {
        assertThatThrownBy(() -> HierarchyValidator.checkParent(USER_STORY, null))
                .hasMessage("A user story must be placed under a feature");
    }

    @Test
    void namesTheExpectedAndTheGivenParent() {
        assertThatThrownBy(() -> HierarchyValidator.checkParent(TASK, EPIC))
                .hasMessage("A task must be placed under a user story, not under an epic");
    }
}
