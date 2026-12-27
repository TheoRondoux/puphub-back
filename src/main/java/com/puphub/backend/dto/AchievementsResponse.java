package com.puphub.backend.dto;

import java.util.List;

public record AchievementsResponse(long unlockedCount, int totalCount, List<AchievementResponse> achievements) {
}
