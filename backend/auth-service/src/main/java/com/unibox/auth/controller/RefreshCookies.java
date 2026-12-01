package com.unibox.auth.controller;

import com.unibox.auth.config.JwtProperties;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Builds the refresh token cookie: HttpOnly, SameSite=Strict, sent to auth endpoints only. */
@Component
class RefreshCookies {

    static final String NAME = "unibox_refresh";
    private static final String PATH = "/api/v1/auth";

    private final JwtProperties properties;
    private final Clock clock;

    RefreshCookies(JwtProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    ResponseCookie create(String token, Instant expiresAt) {
        return base(token).maxAge(Duration.between(clock.instant(), expiresAt)).build();
    }

    ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(properties.secureCookie())
                .sameSite("Strict")
                .path(PATH);
    }
}
