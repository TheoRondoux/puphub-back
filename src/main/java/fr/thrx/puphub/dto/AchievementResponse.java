package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.AchievementCategory;
import fr.thrx.puphub.model.AchievementStatus;
import java.time.LocalDate;

public record AchievementResponse(
        String code,
        AchievementCategory category,
        AchievementStatus status,
        int progressPercent,
        LocalDate unlockedOn,
        /** Alone time to reach, for solitude achievements only. */
        Integer targetMinutes,
        /** Name typed by the user, for obedience achievements only. */
        String commandName,
        /** Achievement to unlock first, when the status is LOCKED. */
        String requiredCode,
        boolean acknowledged) {
}
