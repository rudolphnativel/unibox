# Unibox backend

Maven multi-module build. Run every check with:

```bash
./mvnw verify
```

`spotless:apply` formats the code (google-java-format, AOSP style). Integration tests (`*IT`) start PostgreSQL with Testcontainers, so Docker must be running.

## Running a service locally

```bash
cd auth-service
cp application-local.example.yml application-local.yml   # ignored by Git
../mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

## auth-service configuration

| Variable | Required | Purpose |
| --- | --- | --- |
| `AUTH_DB_URL`, `AUTH_DB_USERNAME`, `AUTH_DB_PASSWORD` | yes | PostgreSQL connection |
| `SMTP_HOST` | yes | SMTP server used for account emails |
| `SMTP_PORT` | no (587) | 587 with STARTTLS, or 465 with `SMTP_SSL=true` and `SMTP_STARTTLS=false` |
| `SMTP_USERNAME`, `SMTP_PASSWORD` | depends on the server | SMTP credentials |
| `SMTP_AUTH`, `SMTP_STARTTLS`, `SMTP_SSL` | no | Transport options |
| `MAIL_FROM` | yes | Sender address of account emails |
| `FRONTEND_BASE_URL` | yes | Base URL used in email links |
| `API_DOCS_ENABLED` | no (false) | Exposes `/v3/api-docs` and Swagger UI |

Typical SMTP settings: Gmail `smtp.gmail.com:587` with an app password, Hostinger `smtp.hostinger.com:465` (SSL), OVH `ssl0.ovh.net:465` (SSL).

## gateway configuration

| Variable | Required | Purpose |
| --- | --- | --- |
| `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD` | yes | Rate-limit counters |
| `AUTH_SERVICE_URI`, `MAIL_SERVICE_URI` | yes | Service instances behind the gateway |
| `JWK_SET_URI` | yes | Public keys of the auth service, e.g. `http://auth-service:8081/.well-known/jwks.json` |
| `ALLOWED_ORIGIN` | yes | The only origin allowed by CORS, the frontend URL |
| `JWT_ISSUER` | no (`unibox-auth`) | Expected token issuer |
| `API_DOCS_ENABLED` | no (false) | Relays `/v3/api-docs/auth` and `/v3/api-docs/mail` |

## mail-service configuration

| Variable | Required | Purpose |
| --- | --- | --- |
| `MAIL_DB_URL`, `MAIL_DB_USERNAME`, `MAIL_DB_PASSWORD` | yes | PostgreSQL connection |
| `JWK_SET_URI` | yes | Public keys of the auth service |
| `JWT_ISSUER` | no (`unibox-auth`) | Expected token issuer |
| `API_DOCS_ENABLED` | no (false) | Exposes `/v3/api-docs` and Swagger UI |
