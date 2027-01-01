package fr.thrx.puphub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import java.util.Set;

/** Both the request and the response of the reminder settings endpoint. */
public record ReminderSettingsBody(
        @NotNull @Size(max = 24) Set<@NotNull LocalTime> walkTimes,
        @NotNull @Size(max = 12) Set<@NotNull LocalTime> mealTimes,
        @NotNull @Min(0) @Max(120) Integer walkReminderMinutesBefore,
        @NotNull LocalTime solitudeTime,
        @NotNull Boolean quietHoursEnabled,
        @NotNull LocalTime quietStart,
        @NotNull LocalTime quietEnd) {
}
