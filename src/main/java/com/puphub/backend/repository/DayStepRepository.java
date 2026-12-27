package com.puphub.backend.repository;

import com.puphub.backend.model.DayStep;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DayStepRepository extends JpaRepository<DayStep, Long> {

    List<DayStep> findByPuppyIdAndDateOrderByPlannedTimeAscIdAsc(Long puppyId, LocalDate date);

    Optional<DayStep> findByIdAndPuppyId(Long id, Long puppyId);

    /** Returns 1 if the caller is the first to plan this day, 0 if it was already planned. */
    @Modifying
    @Query(value = "INSERT INTO day_plan (puppy_id, day) VALUES (:puppyId, :date) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    int claimDay(Long puppyId, LocalDate date);

    @Query(value = "SELECT day FROM day_plan WHERE puppy_id = :puppyId AND day >= :from", nativeQuery = true)
    List<LocalDate> findPlannedDays(Long puppyId, LocalDate from);
}
