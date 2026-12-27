package com.puphub.backend.repository;

import com.puphub.backend.model.ExerciseSession;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExerciseSessionRepository extends JpaRepository<ExerciseSession, Long> {

    Optional<ExerciseSession> findByIdAndPuppyId(Long id, Long puppyId);

    List<ExerciseSession> findByPuppyIdOrderByOccurredAtDescIdDesc(Long puppyId);

    List<ExerciseSession> findByPuppyIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtDesc(
            Long puppyId, LocalDateTime from, LocalDateTime to);
}
