# ADR-0003: No service registry

- Status: accepted
- Date: 2026-12-01

## Context

Microservice stacks often add a registry such as Eureka so that services find each other.

## Decision

Services are addressed by DNS name. Kubernetes `Service` objects and Docker Compose service names already provide discovery and load balancing.

## Consequences

- One less component to run, secure and monitor.
- In Docker Compose, the gateway uses Spring Cloud LoadBalancer with a static list of instances per service.
