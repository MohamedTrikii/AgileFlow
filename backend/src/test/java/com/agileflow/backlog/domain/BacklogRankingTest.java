package com.agileflow.backlog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agileflow.common.error.BusinessRuleException;
import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectDetails;
import com.agileflow.team.domain.Team;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Order of a sibling group (US-11): moves, gapless ranks from 0, limits. */
class BacklogRankingTest {

    private final Project project = new Project(new Team("Core"), new ProjectDetails("AgileFlow", "AGF", null, null, null, null));
    private final List<WorkItem> epics = new ArrayList<>();

    @BeforeEach
    void fourEpicsRankedZeroToThree() {
        for (String title : List.of("A-epic", "B-epic", "C-epic", "D-epic")) {
            WorkItem epic = new WorkItem(project, WorkItemType.EPIC, null, WorkItemContent.of(title, null, Priority.MUST));
            epic.placeLast(epics.size());
            epics.add(epic);
        }
    }

    private static List<String> titles(List<WorkItem> items) {
        return items.stream().map(WorkItem::getTitle).toList();
    }

    private static List<Integer> ranks(List<WorkItem> items) {
        return items.stream().map(WorkItem::getRank).toList();
    }

    @Test
    void aNewItemIsPlacedLast() {
        assertThat(ranks(epics)).containsExactly(0, 1, 2, 3);
    }

    @Test
    void movingTheLastItemFirstShiftsTheOthersDown() {
        List<WorkItem> ordered = BacklogRanking.move(epics, epics.get(3), 0);

        assertThat(titles(ordered)).containsExactly("D-epic", "A-epic", "B-epic", "C-epic");
        assertThat(ranks(ordered)).containsExactly(0, 1, 2, 3);
    }

    @Test
    void movingTheFirstItemLastShiftsTheOthersUp() {
        List<WorkItem> ordered = BacklogRanking.move(epics, epics.get(0), 3);

        assertThat(titles(ordered)).containsExactly("B-epic", "C-epic", "D-epic", "A-epic");
        assertThat(ranks(ordered)).containsExactly(0, 1, 2, 3);
    }

    @Test
    void movingInsideTheGroupKeepsTheItemsBeforeAndAfter() {
        List<WorkItem> ordered = BacklogRanking.move(epics, epics.get(1), 2);

        assertThat(titles(ordered)).containsExactly("A-epic", "C-epic", "B-epic", "D-epic");
    }

    @Test
    void movingToItsOwnPlaceChangesNothing() {
        List<WorkItem> ordered = BacklogRanking.move(epics, epics.get(2), 2);

        assertThat(titles(ordered)).containsExactly("A-epic", "B-epic", "C-epic", "D-epic");
        assertThat(ranks(ordered)).containsExactly(0, 1, 2, 3);
    }

    @Test
    void gapsLeftByEarlierDataAreClosed() {
        epics.get(1).rankAt(5);
        epics.get(2).rankAt(9);
        epics.get(3).rankAt(12);

        assertThat(ranks(BacklogRanking.move(epics, epics.get(0), 0))).containsExactly(0, 1, 2, 3);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 4, 100})
    void refusesARankOutsideTheGroup(int rank) {
        WorkItem first = epics.get(0);

        assertThatThrownBy(() -> BacklogRanking.move(epics, first, rank))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Rank must be between 0 and 3 for this group")
                .extracting("field").isEqualTo("rank");
        assertThat(ranks(epics)).containsExactly(0, 1, 2, 3);
    }

    @Test
    void refusesAnItemFromAnotherGroup() {
        WorkItem stranger = new WorkItem(project, WorkItemType.EPIC, null, WorkItemContent.of("Other", null, Priority.MUST));

        assertThatThrownBy(() -> BacklogRanking.move(epics, stranger, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theGroupReturnedCannotBeChanged() {
        List<WorkItem> ordered = BacklogRanking.move(epics, epics.get(0), 1);
        WorkItem extra = epics.get(0);

        assertThatThrownBy(() -> ordered.add(extra)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void itemsAreReadFromTopToBottomEachRightAfterItsParent() {
        Project p = new Project(new Team("Core"), new ProjectDetails("AgileFlow", "WEB", null, null, null, null));
        WorkItem second = item(p, WorkItemType.EPIC, null, "Second epic", 1, 10L);
        WorkItem first = item(p, WorkItemType.EPIC, null, "First epic", 0, 11L);
        WorkItem featureB = item(p, WorkItemType.FEATURE, first, "Feature B", 1, 20L);
        WorkItem featureA = item(p, WorkItemType.FEATURE, first, "Feature A", 0, 21L);
        WorkItem featureC = item(p, WorkItemType.FEATURE, second, "Feature C", 0, 22L);

        List<WorkItem> ordered = BacklogRanking.inBacklogOrder(List.of(featureC, second, featureB, first, featureA));

        assertThat(titles(ordered)).containsExactly(
                "First epic", "Feature A", "Feature B", "Second epic", "Feature C");
    }

    private static WorkItem item(Project p, WorkItemType type, WorkItem parent, String title, int rank, long id) {
        WorkItem item = new WorkItem(p, type, parent, WorkItemContent.of(title, null, Priority.MUST));
        item.placeLast(rank);
        ReflectionTestUtils.setField(item, "id", id);
        return item;
    }
}
