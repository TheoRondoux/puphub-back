package com.puphub.backend.repository;

import com.puphub.backend.model.DayPlan;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DayPlanRepository extends JpaRepository<DayPlan, DayPlan.Key> {

    List<DayPlan> findByPuppyIdAndDayGreaterThanEqual(Long puppyId, LocalDate from);

    /** Returns 1 if the caller is the first to plan this day, 0 if it was already planned. */
    @Modifying
    @Query("insert into DayPlan (puppyId, day) values (:puppyId, :day) on conflict do nothing")
    int claim(Long puppyId, LocalDate day);
}
