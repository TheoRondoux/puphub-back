package fr.thrx.puphub.service;

import com.interaso.webpush.WebPush;
import fr.thrx.puphub.config.VapidConfig.Vapid;
import fr.thrx.puphub.model.PushSubscription;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Sends through the push service of the browser (RFC 8030), encrypted and signed by the webpush library. */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebPushSender implements PushSender {

    /** A reminder is worthless once its time is long gone. */
    private static final int TTL_SECONDS = (int) Duration.ofMinutes(15).toSeconds();
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final Vapid vapid;
    private final PushEndpointPolicy endpointPolicy;
    private final HttpClient pushHttpClient;

    @Override
    public Outcome send(PushSubscription subscription, byte[] payload) {
        // The endpoint is a secret of the subscriber: only its host is ever logged.
        String host = "unknown host";
        try {
            URI uri = URI.create(subscription.getEndpoint());
            host = uri.getHost();
            if (!endpointPolicy.allows(subscription.getEndpoint())) {
                log.warn("Push endpoint on {} does not resolve to a public address, not sent", host);
                return Outcome.FAILED;
            }
            int status = post(uri, subscription, payload);
            if (status == 404 || status == 410) {
                return Outcome.GONE;
            }
            if (status / 100 != 2) {
                log.warn("Push service {} answered {}", host, status);
                return Outcome.FAILED;
            }
            return Outcome.SENT;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Outcome.FAILED;
        } catch (ExecutionException | TimeoutException | RuntimeException exception) {
            log.warn("Push to {} failed: {}", host, exception.getClass().getSimpleName());
            return Outcome.FAILED;
        }
    }

    private int post(URI uri, PushSubscription subscription, byte[] payload)
            throws InterruptedException, ExecutionException, TimeoutException {
        WebPush webPush = vapid.webPush().orElseThrow();
        Base64.Decoder base64 = Base64.getUrlDecoder();
        HttpRequest.Builder request = HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .POST(HttpRequest.BodyPublishers.ofByteArray(webPush.getBody(payload,
                        base64.decode(subscription.getP256dh()), base64.decode(subscription.getAuth()))));
        webPush.getHeaders(subscription.getEndpoint(), TTL_SECONDS, null, WebPush.Urgency.High)
                .forEach(request::setHeader);

        CompletableFuture<HttpResponse<Void>> response =
                pushHttpClient.sendAsync(request.build(), HttpResponse.BodyHandlers.discarding());
        try {
            // Bounds the whole exchange, including a body that trickles in.
            return response.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS).statusCode();
        } finally {
            response.cancel(true);
        }
    }
}
