package com.puphub.backend.dto;

public record CommandResponse(Long id, String name, int recentSuccesses, int recentAttempts) {
}
