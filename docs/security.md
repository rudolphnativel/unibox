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
- Services publish no port in Docker Compose and use `ClusterIP` services in Kubernetes. `NetworkPolicy` objects only allow gateway → services and services → databases.
- TLS terminates at the ingress, with HSTS and HTTP → HTTPS redirection.
- Security headers on the gateway and the frontend Nginx: strict `Content-Security-Policy` without `unsafe-inline`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `frame-ancestors 'none'`.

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
| Received mail | Script injection | Server-side sanitising and sandboxed rendering |
| Login | Credential stuffing | Rate limiting and progressive lockout |
