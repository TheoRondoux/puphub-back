package fr.thrx.puphub.service;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The server calls whatever endpoint a client registers, so only https URLs of public hosts are accepted.
 * Checked when subscribing and again before each send, as a name may later point elsewhere.
 */
@Component
@RequiredArgsConstructor
public class PushEndpointPolicy {

    private final HostResolver hostResolver;

    public boolean allows(String endpoint) {
        try {
            URI uri = new URI(endpoint);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
                return false;
            }
            InetAddress[] addresses = hostResolver.resolve(uri.getHost());
            return addresses.length > 0 && Arrays.stream(addresses).allMatch(PushEndpointPolicy::isPublic);
        } catch (URISyntaxException | UnknownHostException exception) {
            return false;
        }
    }

    private static boolean isPublic(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return false;
        }
        byte[] bytes = address.getAddress();
        int first = bytes[0] & 0xff;
        int second = bytes[1] & 0xff;
        if (address instanceof Inet4Address) {
            // "This network", carrier-grade NAT, protocol assignments, benchmarking and reserved ranges.
            return first != 0
                    && !(first == 100 && second >= 64 && second <= 127)
                    && !(first == 192 && second == 0 && bytes[2] == 0)
                    && !(first == 198 && (second == 18 || second == 19))
                    && first < 240;
        }
        // IPv6: global unicast only, without the ranges that carry another address inside (Teredo, 6to4).
        boolean teredoOrSpecial = first == 0x20 && second == 0x01 && (bytes[2] & 0xfe) == 0;
        boolean sixToFour = first == 0x20 && second == 0x02;
        return (first & 0xe0) == 0x20 && !teredoOrSpecial && !sixToFour;
    }
}
