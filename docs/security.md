# Security

Only the gateway is reachable from outside. It accepts a single origin, the frontend, and every service validates the access token again.

## Authentication

- Passwords are hashed with Argon2id. Minimum length 12, common passwords rejected, no arbitrary composition rule.
- Access token: JWT signed with RS256, valid 10 minutes, kept in memory by the frontend (never in `localStorage`).
- Refresh token: opaque, stored hashed, sent in an `HttpOnly; Secure; SameSite=Strict` cookie scoped to `/api/v1/auth`. Rotated on every use; reusing an old token revokes the whole token family.
- The auth service publishes its public key on a JWKS endpoint. The gateway and the mail service check signature, issuer, audience and expiry.
- Email verification and password reset tokens: 256 random bits, stored hashed, single use, valid 30 minutes.
- Registration, login and password reset answer the same way whether the account exists or not, to prevent account enumeration.

## Network boundaries

- CORS on the gateway allows one configured origin with credentials. Never `*`.
- Only the frontend publishes a port in Docker Compose (on `127.0.0.1`); it forwards `/api` to the gateway and overwrites `X-Forwarded-For` so that clients cannot spoof the address used for rate limiting. In Kubernetes all services are `ClusterIP`, and default-deny `NetworkPolicy` objects only allow ingress controller → frontend and gateway, gateway → services, mail-service → auth-service (JWKS).
- TLS terminates at the ingress, with HSTS and HTTP → HTTPS redirection.
- Security headers on the gateway and the frontend Nginx: strict `Content-Security-Policy` without `unsafe-inline`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `frame-ancestors 'none'`.

## Frontend

- The access token lives in a signal in memory; nothing is written to `localStorage` or `sessionStorage`. The refresh token cookie is unreadable from scripts.
- State-changing calls that rely on the cookie (`refresh`, `logout`) carry the `X-XSRF-TOKEN` header, copied by Angular from the `XSRF-TOKEN` cookie (double-submit pattern).
- The bearer token is only added to same-origin `/api/` calls, never to other hosts.
- The `returnUrl` used after sign in must be a path of the application, which blocks open redirects.
- Content-Security-Policy served by Nginx: `script-src 'self'`, styles allowed by a per-request nonce that Angular applies to its component styles, `object-src 'none'`, `frame-ancestors 'none'`.
- Received HTML is sanitised by the mail service, then shown in an `iframe` sandboxed without `allow-scripts` and without `allow-same-origin`, with its own policy blocking every remote resource (tracking pixels, remote fonts). The frame inherits the page policy too, so `<style>` blocks of emails are ignored: a deliberate trade-off of layout for safety.
- Client-side validation mirrors the backend rules but is never relied on: the services validate every request.

## OWASP Top 10:2025

| Risk | Measures |
| --- | --- |
| A01 Broken Access Control (including SSRF) | Deny by default. Every mail-service query is scoped by the user id taken from the token, never from the request. Tests check that a user cannot read another user's accounts or messages. SMTP and IMAP hosts are resolved and rejected when private or local; ports are limited to 465, 587 and 993. |
| A02 Security Misconfiguration | Actuator limited to `health` on an internal port. Swagger UI disabled in production. Containers run as non-root with a read-only file system. Generic error messages. |
| A03 Software Supply Chain Failures | Pinned versions, `npm ci`, Dependabot, Trivy scans of dependencies and images, GitHub Actions pinned by commit SHA, CycloneDX SBOM published with each release. |
| A04 Cryptographic Failures | TLS everywhere. Argon2id for passwords. Mail account credentials encrypted with AES-256-GCM, key provided by environment variable or Kubernetes Secret. No secret in Git. |
| A05 Injection | Parameterised JPA queries only. Bean Validation on every DTO. Line breaks rejected in mail headers. HTML of received mail sanitised server-side (OWASP Java HTML Sanitizer) and rendered in a sandboxed `iframe`. |
| A06 Insecure Design | Threat model below. Rate limiting on login, registration, password reset and sending. Per-user sending quota. |
| A07 Authentication Failures | Short-lived tokens, refresh rotation, progressive lockout after repeated failures, logout revokes the refresh token. |
| A08 Software or Data Integrity Failures | Protected branches, mandatory pull requests and green CI. Images built by CI only. Strict JSON deserialisation (unknown properties rejected). |
| A09 Security Logging and Alerting Failures | Security events logged as JSON (login, failure, password reset, mail account added) with a correlation id, never with secrets or message content. |
| A10 Mishandling of Exceptional Conditions | Global exception handler, fail closed, timeouts on every SMTP, IMAP and HTTP connection, transactions rolled back cleanly. |

## Threat model

| Asset | Threat | Mitigation |
| --- | --- | --- |
| User passwords | Database leak | Argon2id hashing |
| Mail account credentials | Database leak | AES-256-GCM encryption, key outside the database |
| Sessions | Token theft through XSS | Access token in memory, refresh token in `HttpOnly` cookie, strict CSP |
| Mail account settings | SSRF towards internal hosts | Host resolution and private address rejection |
| Received mail | Script injection, tracking | Server-side sanitising, sandboxed rendering, remote content blocked |
| Sign in page | Open redirect through `returnUrl` | Only application paths accepted |
| Login | Credential stuffing | Rate limiting and progressive lockout |
