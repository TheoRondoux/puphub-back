package com.puphub.backend.exercise;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record ExerciseRequest(
        Long commandId,
        @Min(1) @Max(1440) Integer aloneMinutes,
        @NotNull Boolean success,
        LocalDateTime occurredAt,
        @Size(max = 500) String note) {

    @AssertTrue(message = "commandId or aloneMinutes is required")
    public boolean isSubjectPresent() {
        return commandId != null || aloneMinutes != null;
    }
}
