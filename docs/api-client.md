# Generated API client

The Angular application never hand-writes HTTP calls to the backend. Its client is
generated with [ng-openapi-gen](https://github.com/cyclosproject/ng-openapi-gen) from the
OpenAPI contracts published by the services.

## Where things live

| Path | Content |
| --- | --- |
| `frontend/openapi/auth.json`, `frontend/openapi/mail.json` | Contract snapshots, owned by the backend |
| `frontend/openapi/ng-openapi-gen.*.json` | Generator settings for each service |
| `frontend/src/app/core/api/auth`, `frontend/src/app/core/api/mail` | Generated client, committed, never edited by hand |
| `frontend/scripts/generate-api.mjs` | Script behind the npm commands below |

Each service has an `OpenApiContractIT` test that compares its live `/v3/api-docs` with the
snapshot. When a controller or DTO changes, the test rewrites the snapshot and fails, so the
contract change shows up in the same pull request as the backend change.

## Updating the client

From the committed snapshots (the usual case, no backend needed):

```bash
cd frontend
npm run api:generate
```

From a running stack, through the gateway:

```bash
# The gateway exposes /v3/api-docs/auth and /v3/api-docs/mail when API_DOCS_ENABLED=true
API_GATEWAY_URL=http://localhost:8080 npm run api:generate:live
```

The live mode is handy while a backend change is in progress. Before committing, run the
backend tests so the snapshots are updated, then `npm run api:generate` again: the committed
client must always match the committed snapshots.

## Checks

`npm run api:check` regenerates the client and fails if the result differs from what is
committed. The frontend workflow runs it on every pull request.

## Usage rules

- Inject the generated services (for example `AuthenticationService`); the low-level `fn/`
  functions and the request builder are blocked by ESLint outside the generated folder.
- `core` and `shared` must not import from `features`.
- The API is reached on the same origin (dev proxy or ingress), so the generated clients keep
  an empty root URL. The XSRF token is read from the `XSRF-TOKEN` cookie and sent back in the
  `X-XSRF-TOKEN` header by Angular's HTTP client.
