package com.puphub.backend.dto;

import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        LocalDate date,
        PuppyResponse puppy,
        Cleanliness cleanliness,
        Walks walks,
        Solitude solitude,
        List<DayStepResponse> upcomingSteps,
        List<NeedResponse> latestNeeds,
        WalkResponse latestWalk,
        List<AchievementResponse> achievements,
        List<AchievementResponse> newAchievements) {

    public record Cleanliness(long outdoorToday, int totalToday, int dryNightsLastWeek) {
    }

    public record Walks(int today, int thisWeek, int minutesThisWeek) {
    }

    /** Minutes are null when no step is reached yet, or none is left. */
    public record Solitude(Integer reachedMinutes, Integer nextMinutes) {
    }
}
