package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.DayStep;
import fr.thrx.puphub.model.StepCategory;
import fr.thrx.puphub.model.StepStatus;
import java.time.LocalDate;
import java.time.LocalTime;

public record DayStepResponse(
        Long id, LocalDate date, String title, StepCategory category, StepStatus status,
        LocalTime plannedTime, LocalTime actualTime, String location, String note) {

    public static DayStepResponse from(DayStep step) {
        return new DayStepResponse(step.getId(), step.getDate(), step.getTitle(), step.getCategory(),
                step.getStatus(), step.getPlannedTime(), step.getActualTime(), step.getLocation(), step.getNote());
    }
}
