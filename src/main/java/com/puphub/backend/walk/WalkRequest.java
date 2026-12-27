package com.puphub.backend.walk;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record WalkRequest(
        @NotNull LocalDateTime startedAt,
        @NotNull @Min(1) @Max(1440) Integer durationMinutes,
        @Size(max = 120) String location,
        @Size(max = 500) String note) {
}
