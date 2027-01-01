package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.SentReminder;
import fr.thrx.puphub.model.StepCategory;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SentReminderRepository extends JpaRepository<SentReminder, SentReminder.Key> {

    /** Returns 1 if the caller is the first to take this reminder, 0 if it was already taken. */
    @Modifying
    @Query("""
            insert into SentReminder (puppyId, category, plannedAt)
            values (:puppyId, :category, :plannedAt) on conflict do nothing
            """)
    int claim(Long puppyId, StepCategory category, LocalDateTime plannedAt);

    @Modifying
    @Query("delete from SentReminder r where r.plannedAt < :before")
    void deleteOlderThan(LocalDateTime before);
}
