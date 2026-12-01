package com.unibox.gateway.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "unibox.gateway")
public record GatewayProperties(
        @NotBlank String allowedOrigin,
        @NotBlank String audience,
        @NotBlank String issuer,
        @NotBlank String jwkSetUri,
        boolean exposeApiDocs,
        @Valid @NotNull RateLimit rateLimit) {

    /** Fixed-window limits per client address. */
    public record RateLimit(
            @Min(1) int sensitivePerWindow,
            @Min(1) int defaultPerWindow,
            @NotNull Duration window) {}
}
