package com.agileflow.planning.infrastructure;

import com.agileflow.planning.domain.Sprint;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SprintRepository extends JpaRepository<Sprint, Long> {

    List<Sprint> findByPlanningIdOrderByStartDateAscIdAsc(Long planningId);

    Optional<Sprint> findByIdAndPlanningId(Long id, Long planningId);
}
