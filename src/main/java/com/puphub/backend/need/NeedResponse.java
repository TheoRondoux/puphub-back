package com.puphub.backend.need;

import java.time.LocalDateTime;

public record NeedResponse(
        Long id, NeedType type, LocalDateTime occurredAt, boolean outdoor, String location, String note) {

    public static NeedResponse from(Need need) {
        return new NeedResponse(need.getId(), need.getType(), need.getOccurredAt(), need.isOutdoor(),
                need.getLocation(), need.getNote());
    }
}
