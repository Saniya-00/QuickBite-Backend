# QuickBite Backend

QuickBite is a Spring Boot microservices backend for authentication, restaurant and menu management, order placement, mock payment processing, and notifications.

## Architecture

All services use Java 21, Spring Boot 4.1.1, and Spring Cloud 2025.1.3. Service-to-service discovery uses Eureka; the API Gateway routes client traffic through Eureka; Order Service calls Payment Service through OpenFeign.

| Service | Responsibility | Port | PostgreSQL database |
| --- | --- | ---: | --- |
| Eureka Server | Service registry | 8761 | - |
| API Gateway | Client entry point and service routes | 8080 | - |
| Auth Service | Registration, login, password hashing, and JWT issuance | 8081 | `quickbite_auth` |
| Restaurant Service | Restaurants, menus, and restaurant order decisions | 8082 | `quickbite_restaurant` |
| Order Service | Order creation, status, and retrieval | 8083 | `quickbite_order` |
| Payment Service | Idempotent mock payment processing and payment-event outbox | 8084 | `quickbite_payment` |
| Notification Service | Notification REST API and payment-event consumer | 8085 | `quickbite_notification` |

Each database is PostgreSQL on `localhost:5432` by default, with database user `postgres`. Create all five databases before starting the services. Hibernate currently uses `ddl-auto=update`; additive payment idempotency, outbox, and notification event-deduplication structures are created from the JPA entities.

## Configuration

Set these environment variables before starting the services:

| Variable | Used by | Description |
| --- | --- | --- |
| `DB_PASSWORD` | All database-backed services | PostgreSQL password |
| `JWT_SECRET` | Auth Service | High-entropy signing secret of at least 32 bytes |
| `KAFKA_BOOTSTRAP_SERVERS` | Order, Payment, and Notification Services | Kafka broker list; defaults to `localhost:9092` |
| `PAYMENT_SUCCESS_TOPIC` | Order, Payment, and Notification Services | Payment-success topic; defaults to `quickbite.payment.success.v1` |
| `PAYMENT_OUTBOX_POLL_INTERVAL` | Payment Service | Outbox polling delay in milliseconds; defaults to `1000` |
| `PAYMENT_KAFKA_SEND_TIMEOUT` | Payment Service | Kafka acknowledgement timeout; defaults to `5s` |

No secrets are committed in application configuration. Set the same `DB_PASSWORD` value for every service, and provide `JWT_SECRET` when starting Auth Service.

## Startup

Start PostgreSQL and Kafka, then start the services in this order:

1. Eureka Server
2. Auth, Restaurant, Payment, and Notification Services
3. Order Service
4. API Gateway

Payment Service writes a successful payment and its event to the same PostgreSQL transaction. A scheduled outbox publisher sends committed events to Kafka and marks them published only after broker acknowledgement. Delivery is at least once: Order Service reconciles still-pending orders from the payment event; Notification Service deduplicates by event ID and retries failed processing before routing exhausted retries to its dead-letter topic. Order responses do not wait for notification processing.

The REST notification endpoints remain available independently of Kafka. Existing order-status notifications are dispatched asynchronously by Order Service.

## Resilience

Order Service wraps its Payment Service OpenFeign call with Spring Cloud Circuit Breaker and the Resilience4j Spring Boot 4 module. The `paymentService` breaker uses a count-based sliding window of 10 calls, requires five calls before evaluating a 50% failure threshold, waits 10 seconds before half-open, and permits three half-open calls. The time limiter is configurable and defaults to three seconds.

Communication failures return an explicit pending payment outcome; Order Service persists `PAYMENT_PENDING` and reports the failure instead of treating it as success. Confirmed payment declines persist `PAYMENT_FAILED`. Only a `SUCCESS` response allows the order to become `PLACED`.

## API endpoints

All routes below are available directly on the service and through the API Gateway at `http://localhost:8080`.

### Auth Service

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`
- `GET /api/auth/users` (ADMIN role required)

Registration does not allow assigning the ADMIN role. Auth Service issues JWTs, but the Gateway and other services do not currently enforce those JWTs; do not treat the current setup as production authorization for non-auth routes.

### Restaurant Service

- `GET`, `POST /api/restaurants`
- `GET`, `PUT`, `DELETE /api/restaurants/{restaurantId}`
- `GET /api/restaurants/{restaurantId}/menu`
- `POST /api/restaurants/{restaurantId}/menu`
- `PUT`, `DELETE /api/restaurants/{restaurantId}/menu/{menuItemId}`
- `POST /api/restaurants/{restaurantId}/orders/{orderId}/accept`
- `POST /api/restaurants/{restaurantId}/orders/{orderId}/reject`

### Order Service

- `GET`, `POST /api/orders`
- `GET /api/orders/{orderId}`
- `GET /api/orders/user/{userId}`
- `GET /api/orders/restaurant/{restaurantId}`
- `PUT /api/orders/{orderId}/status`

### Payment Service

- `POST /api/payments`

Repeating a request for the same order and amount returns the existing payment. A different amount for an already-paid order returns a conflict.

### Notification Service

- `POST /api/notifications`
- `GET /api/notifications/user/{userId}`
- `GET /api/notifications/restaurant/{restaurantId}`
- `GET /api/notifications/user/{userId}/unread-count`
- `PUT /api/notifications/{id}/read`
- `PUT /api/notifications/user/{userId}/read-all`
- `DELETE /api/notifications/{id}`
- `GET /api/notifications/health`

## Tests and builds

Run each service independently from the backend directory:

```powershell
mvn -f eureka-server\pom.xml clean test
mvn -f api-gateway\pom.xml clean test
mvn -f auth-service\pom.xml clean test
mvn -f restaurant-service\pom.xml clean test
mvn -f order-service\pom.xml clean test
mvn -f payment-service\pom.xml clean test
mvn -f notification-service\pom.xml clean test
```

Use `clean verify` in place of `clean test` when a full Maven verification is required. Application-context tests that use PostgreSQL need a reachable database and the correct `DB_PASSWORD`; Kafka integration tests need a reachable broker.
