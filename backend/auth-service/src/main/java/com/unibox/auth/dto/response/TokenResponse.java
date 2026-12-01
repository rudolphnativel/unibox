package com.unibox.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/** The refresh token is never in the body: it travels in an HttpOnly cookie. */
public record TokenResponse(
        String accessToken,
        @Schema(example = "Bearer") String tokenType,
        @Schema(description = "Lifetime of the access token in seconds") long expiresIn) {

    @Override
    public String toString() {
        return "TokenResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + "]";
    }
}
