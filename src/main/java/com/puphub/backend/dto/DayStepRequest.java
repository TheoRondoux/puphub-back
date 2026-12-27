package com.puphub.backend.dto;

import com.puphub.backend.model.StepCategory;
import com.puphub.backend.model.StepStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;

public record DayStepRequest(
        @NotBlank @Size(max = 80) String title,
        @NotNull StepCategory category,
        @NotNull StepStatus status,
        @NotNull LocalTime plannedTime,
        LocalTime actualTime,
        @Size(max = 120) String location,
        @Size(max = 500) String note) {
}
