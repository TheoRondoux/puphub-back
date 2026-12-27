package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.AchievementCategory;
import fr.thrx.puphub.model.AchievementStatus;
import java.time.LocalDate;

public record AchievementResponse(
        String code,
        AchievementCategory category,
        String label,
        AchievementStatus status,
        int progressPercent,
        LocalDate unlockedOn,
        String requiredLabel,
        boolean acknowledged) {
}
