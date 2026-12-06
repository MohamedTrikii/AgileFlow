package com.agileflow.backlog.infrastructure;

import com.agileflow.backlog.domain.WorkItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkItemRepository extends JpaRepository<WorkItem, Long> {

    /** The whole backlog of a project, oldest first (ranking arrives with US-11). */
    List<WorkItem> findByProjectIdOrderByIdAsc(Long projectId);

    Optional<WorkItem> findByIdAndProjectId(Long id, Long projectId);
}
