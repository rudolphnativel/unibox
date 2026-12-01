# ADR-0006: Same-origin API and in-memory access token in the frontend

- Status: accepted
- Date: 2026-12-02

## Context

The Angular application calls the gateway with a short-lived access token and renews it with a refresh token. Tokens kept in `localStorage` are readable by any script that runs in the page, and a cross-origin API requires CORS preflights and third-party cookie handling that browsers keep restricting.

## Decision

- The application and the API share one origin: Nginx proxies `/api` in Docker Compose, the Ingress routes `/api` in Kubernetes, and the Angular dev server proxies it during development. The generated clients keep an empty root URL.
- The access token is held in memory only. The refresh token stays in an `HttpOnly; Secure; SameSite=Strict` cookie scoped to `/api/v1/auth`.
- On start the application calls `refresh` to rebuild the session; on a 401 an interceptor refreshes once and replays the request. Concurrent refreshes are merged into one call.
- Cookie-based endpoints are protected by the double-submit CSRF token that Angular sends automatically.

## Consequences

- An XSS flaw could still use the token while the page is open, but cannot steal a long-lived credential; the strict CSP reduces that risk further.
- A reload costs one `refresh` call before the first screen.
- The gateway CORS configuration remains for tools and other origins, but the application does not depend on it.
