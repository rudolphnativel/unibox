# Unibox frontend

Angular application for Unibox.

| Command | Purpose |
| --- | --- |
| `npm ci` | Install the locked dependencies |
| `npm start` | Development server on http://localhost:4200, `/api` proxied to the gateway on 8080 |
| `npm run lint` | ESLint |
| `npm run format:check` | Prettier check |
| `npm test` | Unit tests (Vitest) |
| `npm run build` | Production build in `dist/` |
| `npm run api:generate` | Regenerate the API client from `openapi/*.json` |
| `npm run api:generate:live` | Regenerate it from a running gateway (`API_GATEWAY_URL`) |
| `npm run api:check` | Fail if the committed client is out of date |

## Structure

```
src/app/
  core/       singletons: generated API client, HTTP setup, layout shell
  shared/     reusable presentational pieces
  features/   one lazy-loaded folder per feature (auth, inbox, accounts, compose)
```

See [docs/api-client.md](../docs/api-client.md) for how the client is generated.
