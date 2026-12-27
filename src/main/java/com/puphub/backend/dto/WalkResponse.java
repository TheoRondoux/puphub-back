package com.puphub.backend.dto;

import com.puphub.backend.model.Walk;
import java.time.LocalDateTime;

public record WalkResponse(Long id, LocalDateTime startedAt, int durationMinutes, String location, String note) {

    public static WalkResponse from(Walk walk) {
        return new WalkResponse(walk.getId(), walk.getStartedAt(), walk.getDurationMinutes(),
                walk.getLocation(), walk.getNote());
    }
}
