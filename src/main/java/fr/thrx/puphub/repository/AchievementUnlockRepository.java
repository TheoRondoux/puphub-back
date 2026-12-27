package fr.thrx.puphub.repository;

import fr.thrx.puphub.model.AchievementCode;
import fr.thrx.puphub.model.AchievementUnlock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AchievementUnlockRepository extends JpaRepository<AchievementUnlock, AchievementUnlock.Key> {

    List<AchievementUnlock> findByPuppyId(Long puppyId);

    /** Safe when two requests unlock the same achievement at once. */
    @Modifying
    @Query("""
            insert into AchievementUnlock (puppyId, code, reference, unlockedOn, acknowledged)
            values (:puppyId, :code, :reference, :unlockedOn, false) on conflict do nothing
            """)
    void unlock(Long puppyId, AchievementCode code, Long reference, LocalDate unlockedOn);
}
