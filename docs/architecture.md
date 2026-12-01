# Architecture

## Context

Unibox lets a user register, connect several mail accounts and read and send messages from one interface. The system is split into three Spring Boot applications and one Angular application, deployed independently.

| Component | Responsibility | Data |
| --- | --- | --- |
| `frontend` | Angular SPA served by Nginx | None, no secret on the client |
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
