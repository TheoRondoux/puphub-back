package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.NeedType;
import java.time.LocalDateTime;

public record NeedResponse(
        Long id, NeedType type, LocalDateTime occurredAt, boolean outdoor, String location, String note,
        String createdBy) {
}
