package com.puphub.backend.exercise;

import java.time.LocalDateTime;

public record ExerciseResponse(
        Long id, Long commandId, String commandName, Integer aloneMinutes, boolean success,
        LocalDateTime occurredAt, String note) {
}
