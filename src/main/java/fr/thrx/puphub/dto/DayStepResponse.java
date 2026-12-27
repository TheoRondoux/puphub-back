package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.StepCategory;
import fr.thrx.puphub.model.StepStatus;
import fr.thrx.puphub.model.StepTitleCode;
import java.time.LocalDate;
import java.time.LocalTime;

public record DayStepResponse(
        Long id, LocalDate date, StepTitleCode titleCode, String title, StepCategory category, StepStatus status,
        LocalTime plannedTime, LocalTime actualTime, String location, String note) {
}
