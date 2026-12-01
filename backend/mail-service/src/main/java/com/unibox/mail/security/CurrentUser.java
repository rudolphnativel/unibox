package com.unibox.mail.security;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/** The account owner always comes from the verified token, never from the request. */
public final class CurrentUser {

    private CurrentUser() {}

    public static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
