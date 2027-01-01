package fr.thrx.puphub.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The browser's PushSubscription.toJSON(); its other members, such as expirationTime, are ignored. */
public record PushSubscriptionRequest(
        @NotBlank @Size(max = 2048) String endpoint,
        @NotNull @Valid Keys keys) {

    /** Base64url: an uncompressed P-256 point (65 bytes) and a 16-byte secret. */
    public record Keys(
            @NotNull @Pattern(regexp = "B[A-Za-z0-9_-]{86}=?") String p256dh,
            @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{22}(==)?") String auth) {
    }
}
