package com.unibox.mail.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Inbox synchronisation.
 *
 * @param enabled runs the periodic synchronisation of every account
 * @param interval delay between two runs
 * @param batchSize newest messages read per account and per run
 */
@Validated
@ConfigurationProperties(prefix = "unibox.mail.sync")
public record SyncProperties(
        boolean enabled, @NotNull Duration interval, @Min(1) @Max(500) int batchSize) {}
