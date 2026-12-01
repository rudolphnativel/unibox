package com.unibox.mail.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.unibox.mail.config.MailServiceProperties;
import com.unibox.mail.exception.ForbiddenHostException;
import com.unibox.mail.model.TransportSecurity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Set;

class HostGuardTest {

    private final HostGuard guard =
            new HostGuard(
                    new MailServiceProperties(
                            new MailServiceProperties.Jwt("issuer", "audience", "http://unused"),
                            "unused",
                            false,
                            false,
                            Set.of(465, 587, 993),
                            Duration.ofSeconds(5),
                            10));

    @ParameterizedTest
    @ValueSource(
            strings = {
                "127.0.0.1",
                "10.0.0.8",
                "172.16.4.2",
                "192.168.1.10",
                "169.254.169.254",
                "100.64.0.1",
                "0.0.0.0",
                "::1",
                "fd00::1"
            })
    void refusesInternalAddresses(String address) {
        assertThatThrownBy(() -> guard.check(address, 993, TransportSecurity.SSL))
                .isInstanceOf(ForbiddenHostException.class);
    }

    @Test
    void acceptsAPublicAddressOnAMailPort() {
        assertThatCode(() -> guard.check("93.184.216.34", 465, TransportSecurity.SSL))
                .doesNotThrowAnyException();
    }

    @Test
    void refusesOtherPorts() {
        assertThatThrownBy(() -> guard.check("93.184.216.34", 6379, TransportSecurity.SSL))
                .isInstanceOf(ForbiddenHostException.class);
    }

    @Test
    void refusesClearTextTransport() {
        assertThatThrownBy(() -> guard.check("93.184.216.34", 587, TransportSecurity.NONE))
                .isInstanceOf(ForbiddenHostException.class);
    }
}
