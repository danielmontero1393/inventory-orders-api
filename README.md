# inventory-orders-api

[![CI](https://github.com/danielmontero1393/inventory-orders-api/actions/workflows/ci.yml/badge.svg)](https://github.com/danielmontero1393/inventory-orders-api/actions/workflows/ci.yml)

REST API for inventory and order management, built with Spring Boot and PostgreSQL.

## Status

| Phase | Scope | Status |
|---|---|---|
| 1 | Project skeleton and health check | ✅ Done |
| 2 | PostgreSQL, JPA entities, Flyway migrations | ✅ Done |
| 3 | CRUD endpoints, validation, error handling, OpenAPI docs | ✅ Done |
| 4 | JWT authentication and roles | ✅ Done |
| 5 | Unit and integration tests | 📋 Planned |
| 6 | Docker image | ✅ Done |
| 7 | Deployment | 📋 Planned |

## Automation

- **CI:** GitHub Actions builds the project and runs the tests on every pull request.
- **Docker check:** CI also builds the image, starts it with its database, and runs a smoke test against it.
- **Dependabot:** weekly pull requests for Maven, GitHub Actions, and Docker base image updates.
- **Pull request template:** every PR starts with the same sections.

## Tech stack

Java 21, Spring Boot 4, Spring Data JPA, Spring Security, PostgreSQL 17, Flyway, springdoc-openapi, Testcontainers, Maven, Docker, Docker Compose, GitHub Actions.

## Run locally

Requirements: JDK 21 and Docker.

```bash
docker compose up -d        # start PostgreSQL on localhost:5433

# Choose your own administrator credentials (password: at least 12 characters)
export ADMIN_EMAIL=admin@example.com
export ADMIN_PASSWORD='choose-a-long-password'

./mvnw spring-boot:run      # start the API on localhost:8080
```

The administrator account is created on the first start. There are no default credentials, and no public sign-up.

Check that it is running: <http://localhost:8080/actuator/health>

Interactive API documentation (Swagger UI): <http://localhost:8080/swagger-ui.html>

Flyway creates the schema and loads sample data on first start.

## Run with Docker

Requirements: Docker only. No Java or Maven needed.

```bash
export ADMIN_EMAIL=admin@example.com
export ADMIN_PASSWORD='choose-a-long-password'

docker compose --profile full up -d --build   # build the image and start the API with its database
docker compose --profile full down            # stop (add -v to delete the data)
```

The API is then available at <http://localhost:8080/swagger-ui.html>.

The image is built in two stages, so the final image contains only a Java runtime and the application. It runs as an unprivileged user and reports its health to Docker.

## Authentication

The API uses JSON Web Tokens (JWT). Accounts are the people who operate the system, not the customers who place orders. There is no public sign-up: only an administrator can create accounts.

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/api/v1/auth/login` | Public | Sign in and get an access token |
| GET | `/api/v1/auth/me` | Signed in | Show the email and roles in the current token |
| GET | `/api/v1/users` | `ADMIN` | List accounts |
| POST | `/api/v1/users` | `ADMIN` | Create an account with a role |

| Role | Can do |
|---|---|
| `USER` | Read products, customers, and orders; create orders |
| `ADMIN` | Everything, including changing products, customers, and order status, and managing accounts |

```bash
# Sign in
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "admin@example.com", "password": "choose-a-long-password"}' | jq -r .accessToken)

# Call the API with the token
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/products

# Create a USER account (administrators only)
curl -X POST http://localhost:8080/api/v1/users \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"email": "ana@example.com", "password": "another-long-password", "role": "USER"}'
```

In Swagger UI, sign in with `/api/v1/auth/login`, copy the `accessToken`, and paste it into the **Authorize** dialog.

### Configuration

| Variable | Purpose | Default |
|---|---|---|
| `JWT_SECRET` | Base64 key that signs tokens, at least 32 bytes. Create one with `openssl rand -base64 32`. | Random key on each start |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | First administrator account, created at startup if missing | None |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Database connection | Local database from `compose.yaml` |

Without `JWT_SECRET`, tokens stop working when the application restarts. Always set it in production.

### Security design

- Passwords are hashed with bcrypt and never returned or logged. They must be 12 characters to 72 bytes long.
- Tokens are signed with HS256 and expire after 30 minutes. The API checks the signature, the expiry, and the issuer; it rejects any other algorithm and any token without an expiry.
- The API is stateless: no sessions and no cookies, so CSRF does not apply.
- Access is denied by default. Only the health check, the API documentation, and sign-in are public.
- Every protected endpoint needs a role; a valid token without roles can do nothing.
- A failed sign-in returns the same response, in about the same time, for an unknown email and a wrong password.
- Error responses never explain why a token was rejected.

### Known limitations

- No rate limiting or account lockout on sign-in. In production this belongs in an API gateway or a dedicated filter.
- No refresh tokens and no token revocation: a token stays valid until it expires, even if the account is removed or its role changes.
- No endpoints yet to change a password, change a role, or delete an account.
- Any signed-in account can read all customers and orders, and create orders for any customer.
- The API documentation is public. Disable it in production with `springdoc.api-docs.enabled=false`.
- CORS is not configured yet; it will be added with the web application.

## API

Interactive documentation is available at `/swagger-ui.html`, and the OpenAPI specification at `/v3/api-docs`.

Base path: `/api/v1`. All endpoints below need a token; those that change products, customers, or order status need the `ADMIN` role. List endpoints accept `page`, `size` (up to 100), and `sort` (for example `?page=0&size=20&sort=name,asc`).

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
# List products (see Authentication for how to get $TOKEN)
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/v1/products?size=5"

# Create an order for customer 1: two units of product 3
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"customerId": 1, "items": [{"productId": 3, "quantity": 2}]}'

# Confirm order 1
curl -X PATCH http://localhost:8080/api/v1/orders/1/status \
  -H "Authorization: Bearer $TOKEN" \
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
| 401 | Missing, invalid, or expired token; wrong email or password |
| 403 | The account's role does not allow the operation |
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
