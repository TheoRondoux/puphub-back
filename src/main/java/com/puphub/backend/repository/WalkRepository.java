package com.puphub.backend.repository;

import com.puphub.backend.model.Walk;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalkRepository extends JpaRepository<Walk, Long> {

    Optional<Walk> findByIdAndPuppyId(Long id, Long puppyId);

    Optional<Walk> findFirstByPuppyIdOrderByStartedAtDesc(Long puppyId);

    List<Walk> findByPuppyIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
            Long puppyId, LocalDateTime from, LocalDateTime to);
}
