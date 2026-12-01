package com.unibox.auth.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Token settings. Keys are PEM documents: either the PEM text itself or a resource location such as
 * {@code file:/run/secrets/jwt-private.pem}.
 */
@Validated
@ConfigurationProperties(prefix = "unibox.auth.jwt")
public record JwtProperties(
        @NotBlank String issuer,
        @NotBlank String audience,
        @NotBlank String keyId,
        @NotBlank String privateKey,
        @NotBlank String publicKey,
        @NotNull Duration accessTokenTtl,
        @NotNull Duration refreshTokenTtl,
        @NotNull Boolean secureCookie) {

    @Override
    public String toString() {
        return "JwtProperties[issuer=" + issuer + ", keyId=" + keyId + ", keys=***]";
    }
}
