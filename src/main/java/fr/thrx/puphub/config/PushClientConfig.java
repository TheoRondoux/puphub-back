package fr.thrx.puphub.config;

import fr.thrx.puphub.service.HostResolver;
import java.net.InetAddress;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PushClientConfig {

    @Bean
    HostResolver hostResolver() {
        return InetAddress::getAllByName;
    }

    /** Redirects are not followed: they could lead to an address that was never checked. */
    @Bean
    HttpClient pushHttpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }
}
