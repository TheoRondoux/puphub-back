package com.puphub.backend.achievement;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GoalsBody(
        @NotNull @Min(1) @Max(365) Integer nightStreakGoal,
        @NotNull @Min(1) @Max(365) Integer dayStreakGoal) {
}
