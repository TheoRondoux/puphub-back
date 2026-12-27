package com.puphub.backend.dto;

import com.puphub.backend.model.NeedType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record NeedRequest(
        @NotNull NeedType type,
        @NotNull LocalDateTime occurredAt,
        @NotNull Boolean outdoor,
        @Size(max = 120) String location,
        @Size(max = 500) String note) {
}
