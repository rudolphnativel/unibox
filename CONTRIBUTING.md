# Contributing

## Branches

| Branch | Purpose | Rules |
| --- | --- | --- |
| `main` | Released code, one tag per milestone | Protected, pull requests from `develop` only |
| `develop` | Integration | Protected, pull requests from feature branches only |
| `feature/US-XX-short-description` | One user story | Created from `develop`, deleted after merge |

Direct pushes to `main` and `develop` are disabled. A pull request needs a green CI before it can be merged.

## Commits

Commits follow [Conventional Commits](https://www.conventionalcommits.org/):

```
feat(auth): add password reset flow
fix(mail): close IMAP folder on timeout
test(gateway): cover CORS rejection
docs: describe API client generation
```

Allowed types: `feat`, `fix`, `refactor`, `test`, `docs`, `build`, `ci`, `chore`, `perf`. Keep commits small and focused.

## Pull requests

- Title: `US-XX – short title`.
- Fill in the pull request template, including how to test.
- Feature branches are squash-merged into `develop`; `develop` is merged into `main` with a merge commit.

## Architecture rules

These rules are enforced by tests (ArchUnit, ESLint) and reviews:

- Controllers depend on services and DTOs only, never on entities or repositories.
- Entities are converted to DTOs with MapStruct mappers inside the service layer.
- Response DTOs never carry passwords, hashes or secrets.
- The Angular application never hand-writes API models or HTTP calls: the client is generated from the services' OpenAPI contracts.

## Secrets

Never commit secrets, even fake ones that look real. Configuration files ending in `-example` or `.example` hold placeholders and document every variable. Gitleaks runs in CI and as a pre-commit hook: install it once with `pre-commit install`.
