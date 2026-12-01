package com.unibox.auth.dto.internal;

import java.time.Instant;

/**
 * Tokens handed to the controller: the access token goes in the body, the refresh one in a cookie.
 */
public record IssuedTokens(
        String accessToken,
        long accessTokenExpiresIn,
        String refreshToken,
        Instant refreshTokenExpiresAt) {

    @Override
    public String toString() {
        return "IssuedTokens[accessTokenExpiresIn=" + accessTokenExpiresIn + "]";
    }
}
