package com.puphub.backend.service;

import com.puphub.backend.model.ExerciseSession;
import java.util.List;

public final class ExerciseRules {

    /** A command is mastered when its last N attempts were all successful. */
    public static final int MASTERY_ATTEMPTS = 5;

    private ExerciseRules() {
    }

    /** Successes among the most recent attempts; the sessions must be ordered newest first. */
    public static int recentSuccesses(List<ExerciseSession> newestFirst, Long commandId) {
        return (int) recent(newestFirst, commandId).stream().filter(ExerciseSession::isSuccess).count();
    }

    public static int recentAttempts(List<ExerciseSession> newestFirst, Long commandId) {
        return recent(newestFirst, commandId).size();
    }

    private static List<ExerciseSession> recent(List<ExerciseSession> newestFirst, Long commandId) {
        return newestFirst.stream()
                .filter(session -> commandId.equals(session.getCommandId()))
                .limit(MASTERY_ATTEMPTS)
                .toList();
    }
}
