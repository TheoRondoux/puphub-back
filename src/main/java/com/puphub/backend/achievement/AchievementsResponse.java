package com.puphub.backend.achievement;

import java.util.List;

public record AchievementsResponse(long unlockedCount, int totalCount, List<AchievementResponse> achievements) {
}
