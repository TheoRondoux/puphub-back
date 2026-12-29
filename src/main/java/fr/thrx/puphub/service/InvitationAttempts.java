package fr.thrx.puphub.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Invitation codes are short, so each account only gets a few wrong guesses. Kept in memory. */
@Component
@RequiredArgsConstructor
public class InvitationAttempts {

    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private record Attempts(int count, Instant since) {
    }

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    /** Counts an attempt before it is checked, so that parallel requests cannot exceed the limit. */
    public void register(String username) {
        Instant now = clock.instant();
        Attempts current = attempts.compute(username, (name, previous) ->
                previous == null || !previous.since().plus(WINDOW).isAfter(now)
                        ? new Attempts(1, now)
                        : new Attempts(previous.count() + 1, previous.since()));
        if (current.count() > MAX_FAILURES) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts, try again later");
        }
    }

    public void reset(String username) {
        attempts.remove(username);
    }
}
