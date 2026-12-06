package com.agileflow.project.infrastructure;

import com.agileflow.project.domain.Project;
import com.agileflow.project.domain.ProjectStatus;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, Long>, JpaSpecificationExecutor<Project> {

    boolean existsByKey(String key);

    boolean existsByKeyAndIdNot(String key, Long id);

    @EntityGraph(attributePaths = {"team", "planning"})
    Optional<Project> findWithTeamById(Long id);

    @Override
    @EntityGraph(attributePaths = {"team", "planning"})
    List<Project> findAll(Specification<Project> spec, Sort sort);

    @Query("select p.status as status, count(p) as count from Project p group by p.status")
    List<StatusCount> countByStatus();

    @Query("select p.status as status, count(p) as count from Project p"
            + " where p.team.id in :teamIds group by p.status")
    List<StatusCount> countByStatusInTeams(@Param("teamIds") Collection<Long> teamIds);

    /** One row of a "projects per status" count. */
    interface StatusCount {
        ProjectStatus getStatus();

        long getCount();
    }

    static Specification<Project> hasStatus(ProjectStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    /** Only projects of these teams; {@code null} means no restriction (administrator). */
    static Specification<Project> inTeams(Collection<Long> teamIds) {
        return (root, query, cb) -> teamIds == null ? null : root.get("team").get("id").in(teamIds);
    }

    /** Case-insensitive match on name or key; LIKE wildcards typed by the user are escaped. */
    static Specification<Project> matches(String search) {
        return (root, query, cb) -> {
            if (search == null || search.isBlank()) {
                return null;
            }
            String escaped = search.trim().toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            String pattern = "%" + escaped + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("name")), pattern, '\\'),
                    cb.like(cb.lower(root.get("key")), pattern, '\\'));
        };
    }
}
