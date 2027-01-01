package fr.thrx.puphub.dto;

import jakarta.validation.constraints.NotNull;

/** Both the request and the response: the reminders an account wants on its devices. */
public record PushPreferencesBody(
        @NotNull Boolean walkReminderEnabled,
        @NotNull Boolean mealReminderEnabled,
        @NotNull Boolean solitudeReminderEnabled) {
}
