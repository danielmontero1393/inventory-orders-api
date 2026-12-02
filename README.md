# inventory-orders-api

[![CI](https://github.com/danielmontero1393/inventory-orders-api/actions/workflows/ci.yml/badge.svg)](https://github.com/danielmontero1393/inventory-orders-api/actions/workflows/ci.yml)

REST API for inventory and order management, built with Spring Boot and PostgreSQL.

## Status

| Phase | Scope | Status |
|---|---|---|
| 1 | Project skeleton and health check | ✅ Done |
| 2 | PostgreSQL, JPA entities, Flyway migrations | ✅ Done |
| 3 | CRUD endpoints, validation, error handling, OpenAPI docs | ✅ Done |
| 4 | JWT authentication and roles | 📋 Planned |
| 5 | Unit and integration tests | 📋 Planned |
| 6 | Dockerfile | 📋 Planned |
| 7 | Deployment | 📋 Planned |

## Automation

- **CI:** GitHub Actions builds the project and runs the tests on every pull request.
- **Dependabot:** weekly pull requests for dependency updates.
- **Pull request template:** every PR starts with the same sections.

## Tech stack

Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL 17, Flyway, springdoc-openapi, Testcontainers, Maven, Docker Compose, GitHub Actions.

## Run locally

Requirements: JDK 21 and Docker.

```bash
docker compose up -d        # start PostgreSQL on localhost:5433
./mvnw spring-boot:run      # start the API on localhost:8080
```

Check that it is running: <http://localhost:8080/actuator/health>

Interactive API documentation (Swagger UI): <http://localhost:8080/swagger-ui.html>

Flyway creates the schema and loads sample data on first start.

## API

Interactive documentation is available at `/swagger-ui.html`, and the OpenAPI specification at `/v3/api-docs`.

Base path: `/api/v1`. List endpoints accept `page`, `size`, and `sort` (for example `?page=0&size=20&sort=name,asc`).

| Method | Path | Description |
|---|---|---|
| GET | `/products` | List products |
| GET | `/products/{id}` | Get a product |
| POST | `/products` | Create a product |
| PUT | `/products/{id}` | Update a product |
| DELETE | `/products/{id}` | Delete a product |
| GET | `/customers` | List customers |
| GET | `/customers/{id}` | Get a customer |
| POST | `/customers` | Create a customer |
| PUT | `/customers/{id}` | Update a customer |
| DELETE | `/customers/{id}` | Delete a customer |
| GET | `/customers/{id}/orders` | List a customer's orders |
| GET | `/orders` | List orders, optionally filtered with `?status=` |
| GET | `/orders/{id}` | Get an order with its items |
| POST | `/orders` | Create an order |
| PATCH | `/orders/{id}/status` | Change the status of an order |

### Business rules

- Creating an order takes its items out of stock. If any product lacks stock, the whole order is rejected and nothing is saved.
- Order status flow: `PENDING` → `CONFIRMED` → `SHIPPED`. An order can be cancelled while `PENDING` or `CONFIRMED`.
- Cancelling an order returns its items to stock.
- Products and customers that have orders cannot be deleted.

### Try it

```bash
# List products
curl "http://localhost:8080/api/v1/products?size=5"

# Create an order for customer 1: two units of product 3
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId": 1, "items": [{"productId": 3, "quantity": 2}]}'

# Confirm order 1
curl -X PATCH http://localhost:8080/api/v1/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "CONFIRMED"}'
```

### Errors

Errors use the standard problem details format (RFC 9457):

```json
{
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "errors": {
    "sku": "must not be blank",
    "price": "must be greater than or equal to 0.00"
  }
}
```

| Status | When |
|---|---|
| 400 | Invalid or malformed request |
| 404 | Resource not found |
| 409 | Duplicate SKU or email, insufficient stock, invalid status change, or resource still referenced |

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
