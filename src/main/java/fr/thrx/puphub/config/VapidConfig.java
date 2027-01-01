package fr.thrx.puphub.config;

import com.interaso.webpush.VapidKeys;
import com.interaso.webpush.WebPush;
import java.util.Base64;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Slf4j
@Configuration
@EnableScheduling
public class VapidConfig {

    /** The identity of this server towards push services, absent when notifications are not configured. */
    public record Vapid(Optional<WebPush> webPush) {

        /** Base64url, as browsers expect it. */
        public Optional<String> publicKey() {
            return webPush.map(push -> Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(push.getVapidKeys().getApplicationServerKey()));
        }
    }

    @Bean
    Vapid vapid(@Value("${app.push.vapid.public-key}") String publicKey,
            @Value("${app.push.vapid.private-key}") String privateKey,
            @Value("${app.push.vapid.subject}") String subject) {
        if (Stream.of(publicKey, privateKey, subject).allMatch(String::isBlank)) {
            log.info("No VAPID keys: push notifications are disabled");
            return new Vapid(Optional.empty());
        }
        // A partial or wrong configuration stops the startup rather than silently sending nothing.
        if (Stream.of(publicKey, privateKey, subject).anyMatch(String::isBlank)) {
            throw new IllegalStateException("Set all of VAPID_PUBLIC_KEY, VAPID_PRIVATE_KEY and VAPID_SUBJECT, or none");
        }
        VapidKeys keys = VapidKeys.fromUncompressedBytes(publicKey.strip(), privateKey.strip());
        return new Vapid(Optional.of(new WebPush(subject.strip(), keys)));
    }
}
