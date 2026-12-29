package fr.thrx.puphub.dto;

import java.time.LocalDateTime;

public record InvitationResponse(String code, LocalDateTime expiresAt) {
}
