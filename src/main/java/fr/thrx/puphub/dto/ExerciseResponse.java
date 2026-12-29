package fr.thrx.puphub.dto;

import java.time.LocalDateTime;

public record ExerciseResponse(
        Long id, Long commandId, String commandName, Integer aloneMinutes, boolean success,
        LocalDateTime occurredAt, String note, String createdBy) {
}
