package fr.thrx.puphub.dto;

public record CommandResponse(Long id, String name, int recentSuccesses, int recentAttempts) {
}
