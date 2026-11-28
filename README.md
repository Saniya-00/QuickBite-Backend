# QuickBite Backend

QuickBite is an enterprise food delivery and order orchestration backend designed to support restaurant browsing, order placement, digital payment processing, and restaurant order management during high traffic.

## Architecture

The project follows a microservices architecture with the following services:

- Eureka Server – Service discovery and registration
- Auth Service – User registration, login, password security, and JWT authentication
- Restaurant Service – Restaurant and menu management, and order acceptance/rejection
- Order Service – Order creation, order status management, and order retrieval
- Payment Service – Payment processing for orders
- API Gateway – Single entry point for routing requests to backend services

## Technologies Used

- Java 17
- Spring Boot
- Spring Cloud
- Spring Data JPA / Hibernate
- Spring Security
- JWT
- Spring Cloud Gateway
- Netflix Eureka
- OpenFeign
- Spring Cloud LoadBalancer
- PostgreSQL
- Maven
- Postman
- Git and GitHub

## Microservices

### 1. Eureka Server

Runs on:

`http://localhost:8761`

Provides service registration and discovery for the QuickBite microservices.

### 2. Auth Service

Runs on:

`http://localhost:8081`

Provides:

- User registration
- User login
- Password hashing
- JWT generation and validation

Database:

`quickbite_auth`

### 3. Restaurant Service

Runs on:

`http://localhost:8082`

Provides:

- Restaurant management
- Menu management
- Restaurant menu browsing
- Accepting orders
- Rejecting orders

Database:

`quickbite_restaurant`

### 4. Order Service

Runs on:

`http://localhost:8083`

Provides:

- Order creation
- Order retrieval
- Orders by user
- Orders by restaurant
- Order status updates

The Order Service communicates with the Payment Service using OpenFeign.

Database:

`quickbite_order`

### 5. Payment Service

Runs on:

`http://localhost:8084`

Provides payment processing for orders.

Database:

`quickbite_payment`

### 6. API Gateway

Runs on:

`http://localhost:8080`

The API Gateway provides a single entry point for client requests and routes requests to the appropriate microservice using Eureka service discovery and load balancing.

## API Routes

Through the API Gateway:

- `/api/auth/**` → Auth Service
- `/api/restaurants/**` → Restaurant Service
- `/api/orders/**` → Order Service
- `/api/payments/**` → Payment Service

## PostgreSQL Databases

The project uses separate PostgreSQL databases for the microservices:

- `quickbite_auth`
- `quickbite_restaurant`
- `quickbite_order`
- `quickbite_payment`

All services use the PostgreSQL user `postgres`.

## Environment Variables

Sensitive credentials are not stored directly in the source code.

The following environment variables are required:

```text
DB_PASSWORD
JWT_SECRET
```

## Notification Service

The Notification Service runs on `http://localhost:8085`, registers with Eureka, and stores notifications in the PostgreSQL database `quickbite_notification`. Create that database manually and set `DB_PASSWORD` before starting the service.

Endpoints are available under `/api/notifications` for creating, listing, marking as read, counting unread notifications, deleting notifications, and checking service health. The gateway route will be added during the integration phase.