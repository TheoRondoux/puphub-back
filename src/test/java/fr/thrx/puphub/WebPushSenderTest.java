package fr.thrx.puphub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.interaso.webpush.VapidKeys;
import com.interaso.webpush.WebPush;
import fr.thrx.puphub.config.VapidConfig.Vapid;
import fr.thrx.puphub.model.PushSubscription;
import fr.thrx.puphub.service.PushEndpointPolicy;
import fr.thrx.puphub.service.PushSender.Outcome;
import fr.thrx.puphub.service.WebPushSender;
import java.net.InetAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** The real delivery, with only the HTTP exchange replaced. */
class WebPushSenderTest {

    private final VapidKeys keys = VapidKeys.generate();
    private final HttpClient httpClient = mock(HttpClient.class);
    private final PushSubscription subscription = new PushSubscription("https://push.test/send/abc",
            Base64.getUrlEncoder().withoutPadding().encodeToString(VapidKeys.generate().getApplicationServerKey()),
            "AAAAAAAAAAAAAAAAAAAAAA");

    @Test
    void sendsAnEncryptedUrgentShortLivedRequest() throws Exception {
        answer(201);

        assertThat(send("93.184.216.34")).isEqualTo(Outcome.SENT);

        ArgumentCaptor<HttpRequest> request = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).sendAsync(request.capture(), any());
        assertThat(request.getValue().method()).isEqualTo("POST");
        assertThat(request.getValue().headers().firstValue("Urgency")).contains("high");
        assertThat(request.getValue().headers().firstValue("TTL")).contains("900");
        assertThat(request.getValue().headers().firstValue("Content-Encoding")).contains("aes128gcm");
        assertThat(request.getValue().headers().firstValue("Authorization")).get().asString().startsWith("vapid t=");
    }

    @Test
    void tellsAForgottenSubscriptionFromAFailure() {
        answer(404);
        assertThat(send("93.184.216.34")).isEqualTo(Outcome.GONE);
        answer(410);
        assertThat(send("93.184.216.34")).isEqualTo(Outcome.GONE);
        answer(500);
        assertThat(send("93.184.216.34")).isEqualTo(Outcome.FAILED);
        when(httpClient.sendAsync(any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new java.io.IOException("refused")));
        assertThat(send("93.184.216.34")).isEqualTo(Outcome.FAILED);
    }

    @Test
    void doesNotCallAHostThatNowResolvesToALocalAddress() {
        assertThat(send("127.0.0.1")).isEqualTo(Outcome.FAILED);

        org.mockito.Mockito.verifyNoInteractions(httpClient);
    }

    private Outcome send(String resolvedAddress) {
        PushEndpointPolicy policy = new PushEndpointPolicy(
                host -> new InetAddress[] {InetAddress.getByName(resolvedAddress)});
        Vapid vapid = new Vapid(Optional.of(new WebPush("mailto:test@example.org", keys)));
        return new WebPushSender(vapid, policy, httpClient)
                .send(subscription, "{}".getBytes(StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unchecked")
    private void answer(int status) {
        HttpResponse<Object> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(httpClient.sendAsync(any(), any())).thenReturn(CompletableFuture.completedFuture(response));
    }
}
