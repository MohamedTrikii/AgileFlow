package com.agileflow.planning.infrastructure;

import com.agileflow.planning.domain.Release;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReleaseRepository extends JpaRepository<Release, Long> {

    List<Release> findByPlanningIdOrderByStartDateAscIdAsc(Long planningId);
}
