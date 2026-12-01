package com.unibox.mail.config;

import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "unibox.mail.jwt")
public record MailServiceProperties(
        @NotBlank String issuer, @NotBlank String audience, @NotBlank String jwkSetUri) {}
