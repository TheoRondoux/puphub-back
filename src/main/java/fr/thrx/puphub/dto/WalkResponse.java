package fr.thrx.puphub.dto;

import java.time.LocalDateTime;

public record WalkResponse(
        Long id, LocalDateTime startedAt, int durationMinutes, String location, String note, String createdBy) {
}
