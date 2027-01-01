package fr.thrx.puphub.service;

import java.net.InetAddress;
import java.net.UnknownHostException;

/** Name resolution, replaceable so that tests do not depend on DNS. */
@FunctionalInterface
public interface HostResolver {

    InetAddress[] resolve(String host) throws UnknownHostException;
}
