package com.puphub.backend.repository;

import com.puphub.backend.model.DayStep;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DayStepRepository extends JpaRepository<DayStep, Long> {

    List<DayStep> findByPuppyIdAndDateOrderByPlannedTimeAscIdAsc(Long puppyId, LocalDate date);

    Optional<DayStep> findByIdAndPuppyId(Long id, Long puppyId);
}
