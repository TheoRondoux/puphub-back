package com.puphub.backend.exercise;

public record CommandResponse(Long id, String name, int recentSuccesses, int recentAttempts) {
}
