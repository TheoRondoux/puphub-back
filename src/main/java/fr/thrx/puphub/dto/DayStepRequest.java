package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.StepCategory;
import fr.thrx.puphub.model.StepStatus;
import fr.thrx.puphub.model.StepTitleCode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;

public record DayStepRequest(
        StepTitleCode titleCode,
        @Size(max = 80) String title,
        @NotNull StepCategory category,
        @NotNull StepStatus status,
        @NotNull LocalTime plannedTime,
        LocalTime actualTime,
        @Size(max = 120) String location,
        @Size(max = 500) String note) {

    @AssertTrue(message = "title or titleCode is required")
    public boolean isTitled() {
        return titleCode != null || (title != null && !title.isBlank());
    }
}
