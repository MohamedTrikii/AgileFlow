package com.agileflow.team.infrastructure;

import com.agileflow.team.domain.Team;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, Long> {

    boolean existsByNameIgnoreCase(String name);

    @EntityGraph(attributePaths = {"members", "members.user"})
    List<Team> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = {"members", "members.user"})
    Optional<Team> findWithMembersById(Long id);
}
