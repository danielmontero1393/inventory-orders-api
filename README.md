# inventory-orders-api

[![CI](https://github.com/danielmontero1393/inventory-orders-api/actions/workflows/ci.yml/badge.svg)](https://github.com/danielmontero1393/inventory-orders-api/actions/workflows/ci.yml)

REST API for inventory and order management, built with Spring Boot and PostgreSQL.

## Status

| Phase | Scope | Status |
|---|---|---|
| 1 | Project skeleton and health check | ✅ Done |
| 2 | PostgreSQL, JPA entities, Flyway migrations | ✅ Done |
| 3 | CRUD endpoints, validation, error handling | 📋 Planned |
| 4 | JWT authentication and roles | 📋 Planned |
| 5 | Unit and integration tests | 📋 Planned |
| 6 | OpenAPI docs and Dockerfile | 📋 Planned |
| 7 | Deployment | 📋 Planned |

## Automation

- **CI:** GitHub Actions builds the project and runs the tests on every pull request.
- **Dependabot:** weekly pull requests for dependency updates.
- **Pull request template:** every PR starts with the same sections.

## Tech stack

Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL 17, Flyway, Testcontainers, Maven, Docker Compose, GitHub Actions.

## Run locally

Requirements: JDK 21 and Docker.

```bash
docker compose up -d        # start PostgreSQL on localhost:5433
./mvnw spring-boot:run      # start the API on localhost:8080
```

Check that it is running: <http://localhost:8080/actuator/health>

Flyway creates the schema and loads sample data on first start.

## Run the tests

```bash
./mvnw test
```

Tests start their own PostgreSQL container with Testcontainers, so Docker must be running.

## Data model

- `products`: SKU, name, price, and stock quantity.
- `customers`: name and unique email.
- `orders`: belongs to a customer; has a status and a total.
- `order_items`: product, quantity, and the unit price at the time of the order.
