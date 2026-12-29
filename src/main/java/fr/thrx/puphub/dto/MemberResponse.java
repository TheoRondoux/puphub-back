package fr.thrx.puphub.dto;

import fr.thrx.puphub.model.MemberRole;
import java.time.LocalDateTime;

public record MemberResponse(String username, MemberRole role, LocalDateTime joinedAt) {
}
