package com.agileflow.planning.infrastructure;

import com.agileflow.planning.domain.Release;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReleaseRepository extends JpaRepository<Release, Long> {

    List<Release> findByPlanningIdOrderByStartDateAscIdAsc(Long planningId);

    Optional<Release> findByIdAndPlanningId(Long id, Long planningId);
}
