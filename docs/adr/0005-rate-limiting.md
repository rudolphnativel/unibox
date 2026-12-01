# ADR-0005: Rate limiting at the gateway

- Status: accepted
- Date: 2026-12-01

## Context

Login, registration and password reset can be abused to guess passwords or to send many emails. Several gateway replicas run at the same time, so a counter kept in memory would let a client multiply its allowance.

## Decision

- The gateway counts requests per client address in Redis, with a fixed window: 10 requests per minute on sensitive auth endpoints, 300 on the rest of the API.
- An atomic Lua script increments the counter and sets its expiry in one call.
- If Redis is unavailable, requests are let through and a warning is logged.

## Consequences

- Limits hold across replicas and restarts of the gateway.
- Failing open favours availability; brute force stays bounded by the account lockout of the auth service.
- A fixed window allows a short burst at window edges, which is acceptable at these limits.
- The client address comes from `X-Forwarded-For` set by the ingress, so the gateway must never be exposed directly.
