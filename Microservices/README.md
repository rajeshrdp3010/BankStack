# Microservices Sample — Spring Boot, JWT Propagation & OpenTelemetry

A Maven multi-module Spring Boot sample demonstrating an API gateway fronting three backend services, with JWT propagation, Kafka-based asynchronous payment requests, role-based security, and end-to-end observability via OpenTelemetry.

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [What's Included](#whats-included)
- [Prerequisites](#prerequisites)
- [Getting Started](#getting-started)
- [Running with Docker](#running-with-docker)
- [Security](#security)
- [API Reference](#api-reference)
- [Example Requests](#example-requests)
- [Postman Testing Guide](#postman-testing-guide)
- [Observability](#observability)
- [Viewing Logs](#viewing-logs)

## Overview

This project is a reference implementation for building a microservices system with Spring Boot and Spring Cloud Gateway. It shows how to:

- Route traffic through a single API gateway
- Propagate JWT/Bearer tokens from an upstream service to downstream services
- Publish payment requests from the order service to Kafka and consume them in the payment service
- Secure CRUD endpoints with role-based HTTP Basic authentication
- Instrument every service with a shared OpenTelemetry configuration

## Architecture

| Service | Port | Responsibility |
|---|---|---|
| API Gateway | `8080` | Routes external traffic to backend services |
| Order Service | `8081` | Manages orders; issues demo JWTs and propagates them downstream |
| Inventory Service | `8082` | Manages product inventory; validates Bearer/JWT tokens |
| Payment Service | `8083` | Processes payments |

**Gateway routing:**

| Route | Destination |
|---|---|
| `POST /orders/checkout` | order-service |
| `GET \| POST \| PUT \| DELETE /orders/...` | order-service |
| `GET /inventory/{skuCode}` | inventory-service |
| `GET \| POST \| PUT \| DELETE /products/...` | inventory-service |
| `POST /payments` | payment-service |

## What's Included

- Separate Spring Boot modules for the API gateway, order, inventory, and payment services
- CRUD REST endpoints for orders and inventory products
- Spring Cloud Gateway routes for `/orders`, `/inventory/**`, `/products/**`, and `/payments`
- JWT/Bearer token propagation from the order service to downstream services
- A Kafka broker in Docker Compose plus `spring-kafka` wiring for each service
- An asynchronous order-to-payment event flow on the `payment-requests` topic
- Shared OpenTelemetry configuration, imported by all services and exported to `http://localhost:4320`
- Basic Spring MVC tests for each service

## Prerequisites

- **Java** (JDK version compatible with the Spring Boot version used in this project)
- **Maven**, installed and available on your `PATH`
- **Docker** and **Docker Compose** (optional, for containerized runs)

## Getting Started

### 1. Build the reactor

Install the project once so the shared observability module is available locally to all services:

```bash
mvn -q -DskipTests install
```

### 2. Start the services

Run each service in its own terminal:

```bash
mvn -f api-gateway/pom.xml -DskipTests spring-boot:run
mvn -f order-service/pom.xml -DskipTests spring-boot:run
mvn -f inventory-service/pom.xml -DskipTests spring-boot:run
mvn -f payment-service/pom.xml -DskipTests spring-boot:run
```

**Windows (PowerShell) shortcut** — start all four services in separate windows at once:

```powershell
Start-Process mvn -ArgumentList '-f api-gateway/pom.xml -DskipTests spring-boot:run'
Start-Process mvn -ArgumentList '-f order-service/pom.xml -DskipTests spring-boot:run'
Start-Process mvn -ArgumentList '-f inventory-service/pom.xml -DskipTests spring-boot:run'
Start-Process mvn -ArgumentList '-f payment-service/pom.xml -DskipTests spring-boot:run'
```

### 3. Run only the API Gateway

If you only need the routing layer (e.g., backend services are running elsewhere), start the gateway on its own:

```bash
mvn -f api-gateway/pom.xml -DskipTests spring-boot:run
```

Spring Cloud Gateway doesn't ship with a built-in admin console. Once it's up on `http://localhost:8080`:

- Open that URL in a browser for a lightweight landing page, or
- Use curl, Postman, or another API client to call routed endpoints directly

Check gateway health and available actuator links:

```bash
curl http://localhost:8080/actuator
```

## Running with Docker

Build all services at once with Docker Compose from the repository root:

```bash
docker compose build
```

Or build individual images:

```bash
docker build -f order-service/Dockerfile -t order-service:latest .
docker build -f inventory-service/Dockerfile -t inventory-service:latest .
docker build -f payment-service/Dockerfile -t payment-service:latest .
docker build -f api-gateway/Dockerfile -t api-gateway:latest .
```

Start the full stack in the background:

```bash
docker compose up -d
```

Kafka is exposed on `localhost:9092` for local development. Containers on the Compose network use `kafka:9092`.

## Security

CRUD APIs use HTTP Basic authentication with two roles:

| Role | Permissions |
|---|---|
| `USER` | All `GET` CRUD endpoints |
| `ADMIN` | All `POST`, `PUT`, and `DELETE` CRUD endpoints |

**Available demo users:**

| Username | Password | Roles |
|---|---|---|
| `user` | `user123` | `USER`, `ADMIN` |
| `test` | `test123` | `USER` |

> **Note:** The `GET /inventory/{skuCode}` availability-check endpoint is the exception — it validates a real Bearer/JWT token rather than HTTP Basic credentials.

## API Reference

### Order Service

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/orders/checkout` | Place an order, persist it, and publish a payment request to Kafka |
| `GET` | `/orders` | List all orders |
| `GET` | `/orders/{orderId}` | Get a single order |
| `POST` | `/orders` | Create an order record |
| `PUT` | `/orders/{orderId}` | Update an order |
| `DELETE` | `/orders/{orderId}` | Delete an order |

### Inventory Service

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/inventory/{skuCode}` | Check product availability (JWT required) |
| `GET` | `/products` | List all products |
| `GET` | `/products/{productId}` | Get a single product |
| `POST` | `/products` | Create a product |
| `PUT` | `/products/{productId}` | Update a product |
| `DELETE` | `/products/{productId}` | Delete a product |

## Example Requests

All examples route through the gateway at `http://localhost:8080`.

**Place an order (checkout flow):**

```bash
curl -X POST "http://localhost:8080/orders/checkout" \
  -H "Content-Type: application/json" \
  -d '{"skuCode":"sku-123","amount":99.99}'
```

> The order service automatically issues a demo JWT when the `Authorization` header is omitted. Sending `Bearer test-token` will fail, since downstream services expect a real, signed JWT.
> Payment is now asynchronous: the checkout response confirms that the payment request was queued on Kafka, and the payment service processes it from the `payment-requests` topic.

**Authenticated read request (`USER` role):**

```bash
curl -u test:test123 http://localhost:8080/products
```

**Authenticated write request (`ADMIN` role):**

```bash
curl -u user:user123 -X POST "http://localhost:8080/products" \
  -H "Content-Type: application/json" \
  -d '{"skuCode":"sku-999","name":"Laptop","description":"Developer Laptop","quantity":5}'
```

> **Windows PowerShell users:** replace trailing `\` line continuations with `` ` `` and use `curl.exe` instead of `curl` to invoke the native curl binary rather than the `Invoke-WebRequest` alias.

## Postman Testing Guide

All requests below can be made directly to individual services **or** through the API Gateway on port `8080`. The collection file uses the gateway by default.

### Import the collection

A ready-to-import Postman collection is included at [`postman/Microservices-Sample.postman_collection.json`](postman/Microservices-Sample.postman_collection.json).

1. Open Postman → **Import** → select the file above.
2. The collection includes 18 requests with pre-written test assertions and collection variables — no manual setup required.
3. **Run request 1 first** (`POST /orders/checkout`) — its test script automatically extracts the Bearer JWT into the `bearerToken` variable, which requests 11, 16, and 17 depend on.

### Run the full suite with Newman (CLI)

```bash
npm install -g newman
newman run postman/Microservices-Sample.postman_collection.json
```

### Collection variables

| Variable | Default | Description |
|---|---|---|
| `gatewayUrl` | `http://localhost:8080` | API Gateway base URL |
| `orderUrl` | `http://localhost:8081` | Order service direct URL |
| `inventoryUrl` | `http://localhost:8082` | Inventory service direct URL |
| `paymentUrl` | `http://localhost:8083` | Payment service direct URL |
| `adminUser` / `adminPass` | `user` / `user123` | ADMIN-role credentials |
| `readUser` / `readPass` | `test` / `test123` | USER-role credentials |
| `bearerToken` | _(auto-set)_ | Populated by request 1 |
| `createdOrderId` | _(auto-set)_ | Populated by request 3 |
| `createdProductId` | _(auto-set)_ | Populated by request 12 |

---

### Test run results

All 18 requests and their assertions:

| # | Method | Endpoint | Auth | Expected status | Assertion |
|---|---|---|---|---|---|
| 1 | `POST` | `/orders/checkout` | None | **202** | orderId exists, status=PAYMENT_REQUESTED, inventory.available=true, payment.status=PROCESSING |
| 2 | `GET` | `/orders` | Basic USER | **200** | Response is array |
| 3 | `POST` | `/orders` | Basic ADMIN | **201** | id exists, skuCode=sku-456 |
| 4 | `GET` | `/orders/:id` | Basic USER | **200** | skuCode exists |
| 5 | `PUT` | `/orders/:id` | Basic ADMIN | **200** | status=CONFIRMED |
| 6 | `DELETE` | `/orders/:id` | Basic ADMIN | **204** | No content |
| 7 | `GET` | `/orders` | None | **401** | Unauthorized |
| 8 | `POST` | `/orders` | Basic USER | **403** | Forbidden |
| 9 | `GET` | `/products` | Basic USER | **200** | Array with ≥ 3 seed products |
| 10 | `GET` | `/products/1` | Basic USER | **200** | skuCode=sku-123 |
| 11 | `GET` | `/inventory/sku-123` | Bearer JWT | **200** | available=true, skuCode=sku-123 |
| 12 | `POST` | `/products` | Basic ADMIN | **201** | skuCode=sku-999 |
| 13 | `PUT` | `/products/:id` | Basic ADMIN | **200** | quantity=15 |
| 14 | `DELETE` | `/products/:id` | Basic ADMIN | **204** | No content |
| 15 | `POST` | `/products` | Basic USER | **403** | Forbidden |
| 16 | `POST` | `/payments` | Bearer JWT | **200** | status=APPROVED |
| 17 | `POST` | `/payments` | Bearer `invalid-token` | **401** | Unauthorized |
| 18 | `POST` | `/payments` | None | **401** | Unauthorized |

---

### Seed data (Inventory Service)

The inventory database starts with these three products:

| id | sku_code | name | description | quantity |
|---|---|---|---|---|
| 1 | `sku-123` | Television | Smart TV | 10 |
| 2 | `sku-456` | Phone | Android Phone | 25 |
| 3 | `sku-333` | Laptop | Business Laptop | 12 |

---

### Order Service — `http://localhost:8081`

#### 1. POST /orders/checkout — Place an order (public, no auth)

| Field | Value |
|---|---|
| Method | `POST` |
| URL | `http://localhost:8081/orders/checkout` |
| Auth | None |
| Content-Type | `application/json` |

**Request body:**
```json
{
  "skuCode": "sku-123",
  "amount": 99.99
}
```

**Expected response (202 Accepted):**
```json
{
  "orderId": "order-001",
  "status": "PENDING",
  "inventory": {
    "skuCode": "sku-123",
    "available": true,
    "quantity": 10
  },
  "payment": {
    "status": "APPROVED"
  }
}
```

> The order service auto-generates a signed JWT when no `Authorization` header is supplied and propagates it to the inventory and payment services.

---

#### 2. GET /orders — List all orders (USER or ADMIN)

| Field | Value |
|---|---|
| Method | `GET` |
| URL | `http://localhost:8081/orders` |
| Auth | Basic Auth → `test` / `test123` |

**Expected response (200 OK):**
```json
[
  {
    "id": 1,
    "customerName": "Demo User",
    "customerAddress": "100 Main Street",
    "skuCode": "sku-123",
    "quantity": 1,
    "amount": 99.99,
    "status": "PENDING"
  }
]
```

---

#### 3. GET /orders/{orderId} — Get a single order (USER or ADMIN)

| Field | Value |
|---|---|
| Method | `GET` |
| URL | `http://localhost:8081/orders/1` |
| Auth | Basic Auth → `test` / `test123` |

**Expected response (200 OK):** single order object as above.
**Non-existent id:** `404 Not Found`.

---

#### 4. POST /orders — Create an order record (ADMIN only)

| Field | Value |
|---|---|
| Method | `POST` |
| URL | `http://localhost:8081/orders` |
| Auth | Basic Auth → `user` / `user123` |
| Content-Type | `application/json` |

**Request body:**
```json
{
  "customerName": "Demo User",
  "customerAddress": "100 Main Street",
  "skuCode": "sku-123",
  "quantity": 1,
  "amount": 99.99,
  "status": "PENDING"
}
```

**Expected response (201 Created):** the saved order with its generated `id`.
**With USER credentials (`test`/`test123`):** `403 Forbidden`.

---

#### 5. PUT /orders/{orderId} — Update an order (ADMIN only)

| Field | Value |
|---|---|
| Method | `PUT` |
| URL | `http://localhost:8081/orders/1` |
| Auth | Basic Auth → `user` / `user123` |
| Content-Type | `application/json` |

**Request body:**
```json
{
  "customerName": "Demo User",
  "customerAddress": "100 Main Street",
  "skuCode": "sku-123",
  "quantity": 2,
  "amount": 149.99,
  "status": "CONFIRMED"
}
```

**Expected response (200 OK):** updated order object.

---

#### 6. DELETE /orders/{orderId} — Delete an order (ADMIN only)

| Field | Value |
|---|---|
| Method | `DELETE` |
| URL | `http://localhost:8081/orders/1` |
| Auth | Basic Auth → `user` / `user123` |

**Expected response:** `204 No Content`.

---

### Inventory Service — `http://localhost:8082`

#### 7. GET /products — List all products (USER or ADMIN)

| Field | Value |
|---|---|
| Method | `GET` |
| URL | `http://localhost:8082/products` |
| Auth | Basic Auth → `test` / `test123` |

**Expected response (200 OK):**
```json
[
  { "id": 1, "skuCode": "sku-123", "name": "Television", "description": "Smart TV", "quantity": 10 },
  { "id": 2, "skuCode": "sku-456", "name": "Phone", "description": "Android Phone", "quantity": 25 },
  { "id": 3, "skuCode": "sku-333", "name": "Laptop", "description": "Business Laptop", "quantity": 12 }
]
```

---

#### 8. GET /products/{productId} — Get a single product (USER or ADMIN)

| Field | Value |
|---|---|
| Method | `GET` |
| URL | `http://localhost:8082/products/1` |
| Auth | Basic Auth → `test` / `test123` |

**Expected response (200 OK):** single product object.
**Non-existent id:** `404 Not Found`.

---

#### 9. GET /inventory/{skuCode} — Check availability (Bearer JWT required)

This endpoint is secured with a JWT, not HTTP Basic. Use `POST /orders/checkout` first — the returned `inventory.authorizationHeader` field contains a valid Bearer token to reuse here.

| Field | Value |
|---|---|
| Method | `GET` |
| URL | `http://localhost:8082/inventory/sku-123` |
| Auth | Bearer Token → paste token from checkout response |

**Expected response (200 OK):**
```json
{
  "skuCode": "sku-123",
  "available": true,
  "quantity": 10
}
```

**With invalid/missing token:** `401 Unauthorized`.
**With unknown SKU:** `404 Not Found`.

---

#### 10. POST /products — Create a product (ADMIN only)

| Field | Value |
|---|---|
| Method | `POST` |
| URL | `http://localhost:8082/products` |
| Auth | Basic Auth → `user` / `user123` |
| Content-Type | `application/json` |

**Request body:**
```json
{
  "skuCode": "sku-999",
  "name": "Monitor",
  "description": "4K Display",
  "quantity": 8
}
```

**Expected response (201 Created):** saved product with generated `id`.
**With USER credentials:** `403 Forbidden`.

---

#### 11. PUT /products/{productId} — Update a product (ADMIN only)

| Field | Value |
|---|---|
| Method | `PUT` |
| URL | `http://localhost:8082/products/1` |
| Auth | Basic Auth → `user` / `user123` |
| Content-Type | `application/json` |

**Request body:**
```json
{
  "skuCode": "sku-123",
  "name": "Television",
  "description": "4K Smart TV",
  "quantity": 20
}
```

**Expected response (200 OK):** updated product object.

---

#### 12. DELETE /products/{productId} — Delete a product (ADMIN only)

| Field | Value |
|---|---|
| Method | `DELETE` |
| URL | `http://localhost:8082/products/1` |
| Auth | Basic Auth → `user` / `user123` |

**Expected response:** `204 No Content`.

---

### Payment Service — `http://localhost:8083`

#### 13. POST /payments — Process a payment (Bearer JWT required)

| Field | Value |
|---|---|
| Method | `POST` |
| URL | `http://localhost:8083/payments` |
| Auth | Bearer Token → paste token from checkout response |

**Expected response (200 OK):**
```json
{
  "status": "APPROVED"
}
```

**With invalid token:** `401 Unauthorized`.
**With no token:** `401 Unauthorized`.

---

### Security quick-reference

| Scenario | Auth to use in Postman |
|---|---|
| Read orders or products | Basic Auth — `test` / `test123` |
| Create, update, delete orders or products | Basic Auth — `user` / `user123` |
| Checkout flow | No auth (auto-generates JWT) |
| Inventory availability check | Bearer token from a checkout response |
| Process payment directly | Bearer token from a checkout response |
| USER role trying to write | `403 Forbidden` (expected) |
| No credentials on a protected endpoint | `401 Unauthorized` (expected) |

## Observability

All services share a common OpenTelemetry configuration and export traces, metrics, and logs to a local collector.

**Run the collector with Docker** (uses the included [`config.yaml`](config.yaml)):

```bash
docker run --rm -p 4320:4320 \
  -v "${PWD}/config.yaml:/etc/otelcol/config.yaml" \
  otel/opentelemetry-collector:0.156.0 --config=/etc/otelcol/config.yaml
```

The collector prints incoming telemetry directly to the terminal, since the config uses the `debug` exporter. Keep this terminal open to watch traces and metrics as you exercise the APIs.

## Viewing Logs

**With Docker Compose:**

```bash
docker compose logs -f otel-collector
docker compose logs -f api-gateway
docker compose logs -f order-service
docker compose logs -f inventory-service
docker compose logs -f payment-service
```

**With Maven:** if you started services individually via `spring-boot:run`, application logs and collector output remain in the terminal windows that launched them.
