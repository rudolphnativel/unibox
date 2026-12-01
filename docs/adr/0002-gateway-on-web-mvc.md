# ADR-0002: Spring Cloud Gateway on Web MVC

- Status: accepted
- Date: 2026-12-01

## Context

Spring Cloud Gateway exists in a WebFlux (reactive) and a Web MVC (servlet) variant. The two business services use Spring Web MVC and JPA.

## Decision

The gateway uses the Server Web MVC variant.

## Consequences

- One programming model across the back end: same security configuration style, same testing tools, simpler onboarding.
- Virtual threads (Java 21) keep blocking I/O cheap, so the reactive variant brings no decisive throughput gain at this scale.
- Features only available on WebFlux would require revisiting this decision.
