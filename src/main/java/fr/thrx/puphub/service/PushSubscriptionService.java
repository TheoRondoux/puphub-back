package fr.thrx.puphub.service;

import fr.thrx.puphub.config.VapidConfig.Vapid;
import fr.thrx.puphub.dto.PushPreferencesBody;
import fr.thrx.puphub.dto.PushPublicKeyResponse;
import fr.thrx.puphub.dto.PushSubscriptionRequest;
import fr.thrx.puphub.exception.NotFoundException;
import fr.thrx.puphub.mapper.PushPreferencesMapper;
import fr.thrx.puphub.model.PuppyMember;
import fr.thrx.puphub.repository.PuppyMemberRepository;
import fr.thrx.puphub.repository.PushSubscriptionRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** The browsers of an account that receive the reminders of its puppy, and which reminders it wants. */
@Service
@Transactional
@RequiredArgsConstructor
public class PushSubscriptionService {

    private final PushSubscriptionRepository subscriptionRepository;
    private final PuppyMemberRepository memberRepository;
    private final PushEndpointPolicy endpointPolicy;
    private final Vapid vapid;
    private final PushPreferencesMapper preferencesMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PushPublicKeyResponse publicKey(String username) {
        String publicKey = requireEnabled();
        requirePuppy(username);
        return new PushPublicKeyResponse(publicKey);
    }

    public void subscribe(String username, PushSubscriptionRequest request) {
        requireEnabled();
        requirePuppy(username);
        if (!endpointPolicy.allows(request.endpoint())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The endpoint must be a public https URL");
        }
        subscriptionRepository.upsert(request.endpoint(), request.keys().p256dh(), request.keys().auth(), username,
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
    }

    public void unsubscribe(String username, String endpoint) {
        requireEnabled();
        requirePuppy(username);
        if (subscriptionRepository.deleteOwn(endpoint, username) == 0) {
            throw new NotFoundException("Subscription");
        }
    }

    @Transactional(readOnly = true)
    public PushPreferencesBody preferences(String username) {
        requireEnabled();
        return preferencesMapper.toBody(member(username));
    }

    public PushPreferencesBody updatePreferences(String username, PushPreferencesBody body) {
        requireEnabled();
        PuppyMember member = member(username);
        preferencesMapper.update(body, member);
        return preferencesMapper.toBody(member);
    }

    private PuppyMember member(String username) {
        return memberRepository.findById(username).orElseThrow(() -> new NotFoundException("Puppy"));
    }

    /** Returns the public key, or 503 when the server has no VAPID keys. */
    private String requireEnabled() {
        return vapid.publicKey().orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Push notifications are not configured on this server"));
    }

    private void requirePuppy(String username) {
        if (!memberRepository.existsById(username)) {
            throw new NotFoundException("Puppy");
        }
    }
}
