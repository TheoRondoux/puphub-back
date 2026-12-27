package com.puphub.backend.repository;

import com.puphub.backend.model.AchievementUnlock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AchievementUnlockRepository extends JpaRepository<AchievementUnlock, AchievementUnlock.Key> {

    List<AchievementUnlock> findByPuppyId(Long puppyId);

    /** Safe when two requests unlock the same achievement at once. */
    @Modifying
    @Query(value = """
            INSERT INTO achievement_unlock (puppy_id, code, unlocked_on)
            VALUES (:puppyId, :code, :unlockedOn) ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    void unlock(Long puppyId, String code, LocalDate unlockedOn);
}
