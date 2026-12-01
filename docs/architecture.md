# Architecture

## Context

Unibox lets a user register, connect several mail accounts and read and send messages from one interface. The system is split into three Spring Boot applications and one Angular application, deployed independently.

| Component | Responsibility | Data |
| --- | --- | --- |
| `frontend` | Angular SPA served by Nginx, which also proxies `/api` to the gateway in Docker Compose | None, no secret on the client |
| `gateway` | Single public entry point: routing, JWT validation, CORS, security headers, rate limiting, correlation id | Redis (rate-limit counters) |
| `auth-service` | Registration, email verification, login, token refresh and revocation, password reset, JWKS endpoint | PostgreSQL schema `auth` |
| `mail-service` | Mail account settings (encrypted credentials), SMTP sending, IMAP synchronisation | PostgreSQL schema `mail` |

## Containers

```mermaid
flowchart TB
    browser["Browser – Angular SPA"] -->|HTTPS| ingress["Ingress / load balancer (TLS)"]
    ingress --> front["frontend (Nginx)"]
    ingress --> gateway["gateway ×2"]
    subgraph private["Private network"]
        gateway --> auth["auth-service ×2"]
        gateway --> mail["mail-service ×2"]
        gateway --> redis[("Redis")]
        auth --> authdb[("PostgreSQL – auth")]
        mail --> maildb[("PostgreSQL – mail")]
        mail -.->|JWKS| auth
    end
    auth -->|SMTP/TLS| systemSmtp["System SMTP"]
    mail -->|SMTP / IMAP over TLS| providers["Gmail, Hostinger, OVH…"]
```

## Key decisions

- **Stateless services.** No HTTP session; any replica can serve any request, which makes horizontal scaling and load balancing possible.
- **Load balancing.** In Kubernetes each service runs at least two replicas behind a `Service`, scaled by a HorizontalPodAutoscaler. In Docker Compose the gateway balances across replicas with Spring Cloud LoadBalancer.
- **No service registry.** Services are addressed by DNS name (`http://mail-service`), provided by Kubernetes or Compose ([ADR-0003](adr/0003-no-service-registry.md)).
- **Database per service.** The services share no table. The mail service only knows a user through the subject of the JWT.
- **Defence in depth.** The gateway validates the JWT, and each service validates it again with the auth service public key ([ADR-0004](adr/0004-token-strategy.md)).
- **Scheduled jobs.** IMAP synchronisation takes a database lock (ShedLock) so that only one replica runs it at a time.

## Frontend

```
frontend/src/app/
  core/       generated API client, HTTP setup, session, guards, layout shell
  shared/     form helpers, confirmation dialog, placeholders
  features/   auth, inbox, accounts, compose: one lazy-loaded route each
```

- The HTTP client is generated from the OpenAPI contracts of the services and committed; CI fails when it no longer matches them ([api-client.md](api-client.md)).
- The browser talks to a single origin: Nginx in Docker Compose, the Ingress in Kubernetes. No CORS request is needed in normal use ([ADR-0006](adr/0006-frontend-session.md)).
- Components use signals and `OnPush` change detection. ESLint forbids `core` and `shared` from importing `features`, and features from calling the low-level generated functions.

### Session

```mermaid
sequenceDiagram
    participant B as Browser (Angular)
    participant G as Gateway
    participant A as auth-service
    participant M as mail-service
    B->>G: POST /api/v1/auth/login
    G->>A: forward
    A-->>B: access token (body) + refresh cookie (HttpOnly) + XSRF-TOKEN cookie
    B->>G: GET /api/v1/messages, Authorization: Bearer
    G->>M: forward (token checked by both)
    M-->>B: 200
    Note over B: access token expired
    B->>G: GET /api/v1/messages
    G-->>B: 401
    B->>G: POST /api/v1/auth/refresh + X-XSRF-TOKEN
    G->>A: forward
    A-->>B: new access token + rotated refresh cookie
    B->>G: GET /api/v1/messages (retried once)
```

On start, the application calls `refresh` once to restore the session after a reload. Concurrent 401 responses share a single refresh call, so a rotated refresh token is never sent twice.

## Deployment

| Environment | How | Load balancing |
| --- | --- | --- |
| Development | `docker compose up -d` for PostgreSQL, Redis and Mailpit; services from the IDE; `npm start` with a proxy to the gateway | none |
| Docker Compose | `docker compose --profile app up -d --build`: four images, read-only containers, health checks | the gateway uses Spring Cloud LoadBalancer over the instances it knows |
| Kubernetes | Kustomize base and overlays in `deploy/k8s` ([README](../deploy/k8s/README.md)) | Ingress → `Service` → ready pods, HorizontalPodAutoscaler from 2 to 6 replicas |

```mermaid
flowchart LR
    user["Browser"] --> ingress["Ingress (TLS)"]
    ingress -->|"/api"| gwsvc["Service gateway"]
    ingress -->|"/"| frsvc["Service frontend"]
    gwsvc --> gw1["gateway pod"] & gw2["gateway pod"]
    gw1 & gw2 --> authsvc["Service auth-service"] & mailsvc["Service mail-service"]
    authsvc --> a1["auth pod"] & a2["auth pod"]
    mailsvc --> m1["mail pod"] & m2["mail pod"]
```

## Layering inside a service

```mermaid
flowchart LR
    controller["controller<br/>DTO in / DTO out"] --> service["service<br/>business rules, transactions"]
    service --> mapper["mapper<br/>MapStruct"]
    service --> repository["repository<br/>Spring Data JPA"]
    repository --> entity["entity<br/>JPA"]
    mapper --> entity
```

Controllers never see an entity or a repository. These rules are verified by ArchUnit tests in every service.

## Decision records

Architecture decisions are recorded in [docs/adr](adr/).
