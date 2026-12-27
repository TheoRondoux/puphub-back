package com.puphub.backend.exercise;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SolitudeStepRequest(@NotNull @Min(1) @Max(1440) Integer minutes) {
}
