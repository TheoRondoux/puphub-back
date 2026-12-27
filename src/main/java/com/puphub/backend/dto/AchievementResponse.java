package com.puphub.backend.dto;

import com.puphub.backend.model.AchievementCategory;
import com.puphub.backend.model.AchievementStatus;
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
