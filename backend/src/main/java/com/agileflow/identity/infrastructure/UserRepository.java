package com.agileflow.identity.infrastructure;

import com.agileflow.identity.domain.AppUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    /** {@code email} must already be normalised with {@link AppUser#normalizeEmail(String)}. */
    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<AppUser> findAllByOrderByIdAsc();

    List<AppUser> findAllByActiveTrueOrderByFullNameAsc();
}
