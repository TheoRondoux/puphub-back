package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.StepCategory;
import fr.thrx.puphub.model.StepTitleCode;
import java.time.LocalDate;
import java.time.LocalTime;

/** The content of a push message, for the service worker of the front end to word. */
public record ReminderMessage(
        StepCategory type, StepTitleCode titleCode, String title, LocalDate date, LocalTime plannedTime,
        String puppyName) {
}
