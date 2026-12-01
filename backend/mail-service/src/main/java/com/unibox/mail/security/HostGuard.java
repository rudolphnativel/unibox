package com.unibox.mail.security;

import com.unibox.mail.config.MailServiceProperties;
import com.unibox.mail.exception.ForbiddenHostException;
import com.unibox.mail.model.TransportSecurity;

import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Protects against SSRF: users choose the servers this service connects to, so internal addresses,
 * unexpected ports and clear-text transport are refused.
 *
 * <p>The check runs again right before each connection to narrow DNS rebinding windows.
 */
@Component
public class HostGuard {

    private final MailServiceProperties properties;

    public HostGuard(MailServiceProperties properties) {
        this.properties = properties;
    }

    public void check(String host, int port, TransportSecurity security) {
        if (security == TransportSecurity.NONE && !properties.allowInsecureTransport()) {
            throw new ForbiddenHostException("A secure connection (SSL or STARTTLS) is required.");
        }
        if (!properties.allowedPorts().contains(port)) {
            throw new ForbiddenHostException("Port " + port + " is not allowed.");
        }
        if (properties.allowPrivateHosts()) {
            return;
        }
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException exception) {
            throw new ForbiddenHostException("Unknown server: " + host + ".");
        }
        for (InetAddress address : addresses) {
            if (isInternal(address)) {
                throw new ForbiddenHostException("This server address is not allowed.");
            }
        }
    }

    static boolean isInternal(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = bytes[0] & 0xff;
            int second = bytes[1] & 0xff;
            // 0.0.0.0/8 and 100.64.0.0/10 (carrier-grade NAT)
            return first == 0 || (first == 100 && second >= 64 && second <= 127);
        }
        if (address instanceof Inet6Address) {
            // fc00::/7 unique local addresses
            return (bytes[0] & 0xfe) == 0xfc;
        }
        return false;
    }
}
