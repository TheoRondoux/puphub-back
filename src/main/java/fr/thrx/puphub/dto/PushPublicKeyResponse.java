package fr.thrx.puphub.dto;

/** The VAPID public key, to pass as applicationServerKey to PushManager.subscribe. */
public record PushPublicKeyResponse(String publicKey) {
}
