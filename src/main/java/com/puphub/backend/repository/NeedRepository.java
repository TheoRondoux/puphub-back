package com.puphub.backend.repository;

import com.puphub.backend.model.Need;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NeedRepository extends JpaRepository<Need, Long> {

    Optional<Need> findByIdAndPuppyId(Long id, Long puppyId);

    List<Need> findByPuppyIdOrderByOccurredAt(Long puppyId);

    List<Need> findByPuppyIdAndOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtDesc(
            Long puppyId, LocalDateTime from, LocalDateTime to);

    List<Need> findTop3ByPuppyIdOrderByOccurredAtDesc(Long puppyId);
}
