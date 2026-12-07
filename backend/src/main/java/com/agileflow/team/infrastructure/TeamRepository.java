package com.agileflow.team.infrastructure;

import com.agileflow.team.domain.ProjectRole;
import com.agileflow.team.domain.Team;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeamRepository extends JpaRepository<Team, Long> {

    boolean existsByNameIgnoreCase(String name);

    @EntityGraph(attributePaths = {"members", "members.user"})
    List<Team> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = {"members", "members.user"})
    List<Team> findAllByIdInOrderByNameAsc(List<Long> ids);

    @EntityGraph(attributePaths = {"members", "members.user"})
    Optional<Team> findWithMembersById(Long id);

    @Query("select m.team.id from TeamMember m where m.user.id = :userId")
    List<Long> findTeamIdsByMemberUserId(@Param("userId") Long userId);

    @Query("select distinct m.projectRole from TeamMember m where m.user.id = :userId")
    List<ProjectRole> findProjectRolesByMemberUserId(@Param("userId") Long userId);
}
