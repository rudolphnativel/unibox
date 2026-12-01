package com.unibox.mail.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Set;

/**
 * Settings of the mail service, validated at startup.
 *
 * @param credentialsKey base64 AES-256 key encrypting mail account passwords
 * @param allowPrivateHosts accept mail servers on private or local addresses (development only)
 * @param allowInsecureTransport accept connections without TLS (development only)
 * @param allowedPorts ports a mail server may use
 * @param sendQuotaPerHour messages a user may send per hour
 */
@Validated
@ConfigurationProperties(prefix = "unibox.mail")
public record MailServiceProperties(
        @Valid @NotNull Jwt jwt,
        @NotBlank String credentialsKey,
        boolean allowPrivateHosts,
        boolean allowInsecureTransport,
        @NotEmpty Set<Integer> allowedPorts,
        @NotNull Duration connectionTimeout,
        @Min(1) int sendQuotaPerHour) {

    public record Jwt(
            @NotBlank String issuer, @NotBlank String audience, @NotBlank String jwkSetUri) {}

    @Override
    public String toString() {
        return "MailServiceProperties[allowedPorts=" + allowedPorts + ", credentialsKey=***]";
    }
}
