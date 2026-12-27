package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.AchievementCategory;
import fr.thrx.puphub.model.AchievementCode;
import fr.thrx.puphub.model.AchievementStatus;
import java.time.LocalDate;

public record AchievementResponse(
        AchievementCode code,
        AchievementCategory category,
        AchievementStatus status,
        int progressPercent,
        LocalDate unlockedOn,
        /** Alone time to reach, for solitude achievements only. */
        Integer targetMinutes,
        /** The command, for obedience achievements only. */
        Long commandId,
        String commandName,
        /** Alone time to reach first, when the status is LOCKED. */
        Integer requiredMinutes,
        boolean acknowledged) {
}
