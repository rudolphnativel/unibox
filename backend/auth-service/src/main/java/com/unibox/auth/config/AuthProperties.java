package com.unibox.auth.config;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

/**
 * Settings of the auth service, validated at startup so that a missing value stops the application
 * instead of failing later.
 */
@Validated
@ConfigurationProperties(prefix = "unibox.auth")
public record AuthProperties(
        @NotNull URI frontendBaseUrl,
        @NotBlank @Email String mailFrom,
        @NotNull Duration verificationTokenTtl,
        @NotNull Duration passwordResetTokenTtl,
        @Min(3) int maxFailedLogins,
        @NotNull Duration lockDuration) {}
