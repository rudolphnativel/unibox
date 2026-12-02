# Unibox

Unibox is a unified mailbox: connect several mail accounts (Gmail, Hostinger, OVH or any SMTP/IMAP provider) and read and send messages from a single web interface.

It is a demonstration project focused on clean architecture, security and delivery practices rather than on feature count.

## Architecture at a glance

```mermaid
flowchart TB
    browser["Browser – Angular SPA"] -->|HTTPS, single allowed origin| ingress["Ingress / load balancer"]
    ingress --> gateway["Gateway (Spring Cloud Gateway)"]
    subgraph private["Private network"]
        gateway --> auth["auth-service"]
        gateway --> mail["mail-service"]
        auth --> authdb[("PostgreSQL – auth")]
        mail --> maildb[("PostgreSQL – mail")]
        gateway --> redis[("Redis – rate limits")]
    end
    auth -->|SMTP/TLS| systemSmtp["System SMTP"]
    mail -->|SMTP / IMAP over TLS| providers["User mail providers"]
```

- Only the gateway is reachable from outside. Services are private and re-validate every JWT.
- Each service owns its database schema. Services are stateless and run with several replicas.
- JPA entities never leave the service layer: controllers exchange DTOs mapped with MapStruct.

Full details: [docs/architecture.md](docs/architecture.md), [docs/security.md](docs/security.md) and [docs/api-client.md](docs/api-client.md).

## Quick start

Requirements: Docker with Compose, Java 21, Node.js 22.

```bash
cd deploy/compose
cp .env.example .env                    # then replace every change-me value
../scripts/generate-jwt-keys.sh         # RSA key pair in deploy/keys (ignored by Git)
chmod 644 ../keys/jwt-private.pem       # readable by the container user, local machine only
docker compose --profile app up -d --build
```

Open http://localhost:8088. Mailpit catches every email sent by Unibox (account confirmation,
password reset): open http://localhost:8025.

To work on the code, start only the infrastructure with `docker compose up -d` (PostgreSQL, Redis
and Mailpit), run the services from your IDE and the frontend with `npm start`.

## Repository layout

| Path | Content |
| --- | --- |
| `backend/` | Maven multi-module build: `gateway`, `auth-service`, `mail-service` |
| `frontend/` | Angular application, API client generated from the services' OpenAPI contracts |
| `deploy/` | Docker Compose and Kubernetes (Kustomize) manifests, see [deploy/k8s/README.md](deploy/k8s/README.md) |
| `docs/` | Architecture, security, API client guide and architecture decision records |

## Tests

| Level | Where | Run |
| --- | --- | --- |
| Unit and integration (Testcontainers, GreenMail, ArchUnit) | `backend/*/src/test` | `cd backend && ./mvnw verify` |
| Frontend unit (Vitest) | `frontend/src/**/*.spec.ts` | `cd frontend && npm test` |
| End-to-end (Playwright, whole stack in Docker Compose) | `e2e/tests` | start the stack, then `cd e2e && npm ci && npx playwright install chromium && npx playwright test` |

## Releases

Pushing a `vX.Y.Z` tag on `main` publishes the four images to GitHub Container Registry (`ghcr.io/rudolphnativel/unibox-<image>:X.Y.Z`) and creates a GitHub release with CycloneDX SBOMs of the backend and the frontend.

## Git workflow

- `main` is always releasable and tagged at each milestone.
- `develop` is the integration branch.
- Each user story is developed on `feature/US-XX-short-description`, opened as a pull request to `develop`, then squash-merged once CI is green.
- `develop` is merged into `main` through a pull request at the end of each milestone.

See [CONTRIBUTING.md](CONTRIBUTING.md) for commit conventions and the pull request checklist.

## License

[MIT](LICENSE)
