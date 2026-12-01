# ADR-0004: Token strategy

- Status: accepted
- Date: 2026-12-01

## Context

The frontend is a single-page application talking to stateless services. Tokens must survive XSS and CSRF attempts as well as possible.

## Decision

- Short-lived access token (JWT, RS256, 10 minutes) returned in the response body and kept in memory by the frontend.
- Long-lived opaque refresh token in an `HttpOnly; Secure; SameSite=Strict` cookie scoped to `/api/v1/auth`, stored hashed and rotated on each use. Reuse of a rotated token revokes the whole family.
- The auth service exposes its public keys on a JWKS endpoint; the gateway and the mail service validate tokens themselves.

## Consequences

- JavaScript never reads the refresh token, and the access token is lost on page reload, then restored through the refresh cookie.
- `SameSite=Strict` plus the cookie path protect the refresh endpoint against CSRF.
- Revoking an access token before expiry is not possible; the 10-minute lifetime bounds the exposure.
