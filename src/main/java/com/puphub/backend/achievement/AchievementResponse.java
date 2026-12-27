package com.puphub.backend.achievement;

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
