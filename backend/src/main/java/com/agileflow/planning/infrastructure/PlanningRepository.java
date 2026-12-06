package com.agileflow.planning.infrastructure;

import com.agileflow.project.domain.Planning;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlanningRepository extends JpaRepository<Planning, Long> {

    /**
     * The planning, locked until the end of the transaction: two releases added at the same time are checked
     * one after the other against each other (US-14).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Planning p where p.id = :id")
    Optional<Planning> lockById(@Param("id") Long id);
}
