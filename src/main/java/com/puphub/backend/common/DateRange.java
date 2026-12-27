package com.puphub.backend.common;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Half-open time range built from inclusive dates; defaults to the last 30 days. */
public record DateRange(LocalDateTime start, LocalDateTime endExclusive) {

    public static DateRange of(LocalDate from, LocalDate to, LocalDate today) {
        LocalDate last = to != null ? to : today;
        LocalDate first = from != null ? from : last.minusDays(29);
        if (first.isAfter(last)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "from must not be after to");
        }
        return new DateRange(first.atStartOfDay(), last.plusDays(1).atStartOfDay());
    }
}
