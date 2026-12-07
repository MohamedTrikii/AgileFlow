package com.agileflow.backlog.infrastructure;

import com.agileflow.backlog.domain.WorkItem;
import com.agileflow.backlog.domain.WorkItemState;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkItemRepository extends JpaRepository<WorkItem, Long> {

    /** The whole backlog of a project, each sibling group in rank order (US-11), with who is assigned (US-19). */
    @EntityGraph(attributePaths = {"assignee", "backup"})
    List<WorkItem> findByProjectIdOrderByRankAscIdAsc(Long projectId);

    Optional<WorkItem> findByIdAndProjectId(Long id, Long projectId);

    /** An item of a project, locked until the transaction ends, so two moves of it run one after the other (US-21). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkItem w where w.id = :id and w.project.id = :projectId")
    Optional<WorkItem> lockByIdAndProjectId(@Param("id") Long id, @Param("projectId") Long projectId);

    /** The tasks of a story that are not in {@code state}: those not yet Done (US-22). */
    long countByParentIdAndStateNot(Long parentId, WorkItemState state);

    /** Every item planned in a sprint: its stories and their tasks (US-18). */
    List<WorkItem> findBySprintId(Long sprintId);

    /** The children of an item, in rank order. */
    List<WorkItem> findByParentIdOrderByRankAscIdAsc(Long parentId);

    /** The story points planned in each sprint of a project that has any item (US-16); tasks have no points. */
    @Query("select w.sprintId as sprintId, coalesce(sum(w.storyPoints), 0) as points from WorkItem w "
            + "where w.project.id = :projectId and w.sprintId is not null group by w.sprintId")
    List<SprintLoad> loadBySprint(@Param("projectId") Long projectId);

    /**
     * The epics of a project in rank order, locked until the transaction ends, so two reorders or creations
     * in the same group run one after the other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkItem w where w.project.id = :projectId and w.parent is null order by w.rank, w.id")
    List<WorkItem> lockRootItems(@Param("projectId") Long projectId);

    /** The children of {@code parentId} in rank order, locked like {@link #lockRootItems(Long)}. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkItem w where w.parent.id = :parentId order by w.rank, w.id")
    List<WorkItem> lockChildren(@Param("parentId") Long parentId);
}
