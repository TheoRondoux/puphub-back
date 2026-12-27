package com.puphub.backend.dto;

import com.puphub.backend.model.ReminderSettings;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import java.util.Set;
import java.util.TreeSet;

/** Both the request and the response of the reminder settings endpoint. */
public record ReminderSettingsBody(
        @NotNull @Size(max = 24) Set<@NotNull LocalTime> walkTimes,
        @NotNull @Size(max = 12) Set<@NotNull LocalTime> mealTimes,
        @NotNull Boolean walkReminderEnabled,
        @NotNull @Min(0) @Max(120) Integer walkReminderMinutesBefore,
        @NotNull Boolean mealReminderEnabled,
        @NotNull Boolean solitudeReminderEnabled,
        @NotNull LocalTime solitudeTime,
        @NotNull Boolean quietHoursEnabled,
        @NotNull LocalTime quietStart,
        @NotNull LocalTime quietEnd) {

    public static ReminderSettingsBody from(ReminderSettings settings) {
        return new ReminderSettingsBody(new TreeSet<>(settings.getWalkTimes()), new TreeSet<>(settings.getMealTimes()),
                settings.isWalkReminderEnabled(), settings.getWalkReminderMinutesBefore(),
                settings.isMealReminderEnabled(), settings.isSolitudeReminderEnabled(), settings.getSolitudeTime(),
                settings.isQuietHoursEnabled(), settings.getQuietStart(), settings.getQuietEnd());
    }
}
