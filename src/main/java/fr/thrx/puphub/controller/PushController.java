package fr.thrx.puphub.controller;

import fr.thrx.puphub.config.AuthenticationInterceptor;
import fr.thrx.puphub.dto.PushPreferencesBody;
import fr.thrx.puphub.dto.PushPublicKeyResponse;
import fr.thrx.puphub.dto.PushSubscriptionRequest;
import fr.thrx.puphub.dto.PushUnsubscribeRequest;
import fr.thrx.puphub.service.PushSubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Not under a puppy: a subscription belongs to the account, which the service resolves to its puppy. */
@RestController
@RequestMapping("/api/v1/push")
@RequiredArgsConstructor
public class PushController {

    private final PushSubscriptionService subscriptionService;

    @GetMapping("/public-key")
    PushPublicKeyResponse publicKey(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username) {
        return subscriptionService.publicKey(username);
    }

    @GetMapping("/preferences")
    PushPreferencesBody preferences(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username) {
        return subscriptionService.preferences(username);
    }

    @PutMapping("/preferences")
    PushPreferencesBody updatePreferences(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
            @Valid @RequestBody PushPreferencesBody body) {
        return subscriptionService.updatePreferences(username, body);
    }

    @PostMapping("/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void subscribe(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
            @Valid @RequestBody PushSubscriptionRequest request) {
        subscriptionService.subscribe(username, request);
    }

    @DeleteMapping("/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unsubscribe(@RequestAttribute(AuthenticationInterceptor.USERNAME) String username,
            @Valid @RequestBody PushUnsubscribeRequest request) {
        subscriptionService.unsubscribe(username, request.endpoint());
    }
}
