package com.agileflow.planning.infrastructure;

import com.agileflow.planning.domain.Sprint;
import com.agileflow.planning.domain.SprintState;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SprintRepository extends JpaRepository<Sprint, Long> {

    List<Sprint> findByPlanningIdOrderByStartDateAscIdAsc(Long planningId);

    Optional<Sprint> findByIdAndPlanningId(Long id, Long planningId);

    /** The project's sprint in {@code state}; at most one is ACTIVE (US-17). */
    Optional<Sprint> findFirstByPlanningIdAndState(Long planningId, SprintState state);

    /** The last sprint of a planning in {@code state} by end date: the last closed one for the dashboard (US-23). */
    Optional<Sprint> findFirstByPlanningIdAndStateOrderByEndDateDescIdDesc(Long planningId, SprintState state);
}
