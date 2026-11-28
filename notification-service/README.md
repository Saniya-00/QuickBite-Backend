# Notification Service

Standalone QuickBite microservice for storing and querying user and restaurant notifications.

## Configuration

- Port: `8085`
- Service name: `notification-service`
- Eureka: `http://localhost:8761/eureka`
- PostgreSQL database: `quickbite_notification`
- Database user: `postgres`
- Password: set the `DB_PASSWORD` environment variable before starting the service.
- Kafka brokers: `KAFKA_BOOTSTRAP_SERVERS` (defaults to `localhost:9092`)
- Payment-success topic: `PAYMENT_SUCCESS_TOPIC` (defaults to `quickbite.payment.success.v1`)

Create the database manually before first startup:

```sql
CREATE DATABASE quickbite_notification;
```

Hibernate is configured with `spring.jpa.hibernate.ddl-auto=update`.

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/notifications` | Create a notification |
| `GET` | `/api/notifications/user/{userId}` | List a user's notifications, newest first |
| `GET` | `/api/notifications/restaurant/{restaurantId}` | List a restaurant's notifications, newest first |
| `GET` | `/api/notifications/user/{userId}/unread-count` | Get a user's unread count |
| `PUT` | `/api/notifications/{id}/read` | Mark one notification as read |
| `PUT` | `/api/notifications/user/{userId}/read-all` | Mark all of a user's notifications as read |
| `DELETE` | `/api/notifications/{id}` | Delete a notification |
| `GET` | `/api/notifications/health` | Health check (`UP`) |

The create request requires at least one of `userId` or `restaurantId`, plus `type`, `title`, and `message`. `orderId` and either recipient ID may be omitted where not applicable.

The service also consumes successful payment events from Kafka. Failed event processing is retried and then routed to the topic's dead-letter topic. Notifications created from payment events are deduplicated by event ID; REST-created notifications and all existing endpoints remain available.

## Example requests

Create a notification:

```powershell
curl.exe -X POST http://localhost:8085/api/notifications `
  -H "Content-Type: application/json" `
  -d '{"userId":42,"orderId":1001,"type":"ORDER_PLACED","title":"Order placed","message":"Your order has been placed."}'
```

List a user's notifications:

```powershell
curl.exe http://localhost:8085/api/notifications/user/42
```

Get unread count:

```powershell
curl.exe http://localhost:8085/api/notifications/user/42/unread-count
```

Mark one notification as read:

```powershell
curl.exe -X PUT http://localhost:8085/api/notifications/1/read
```

No email delivery is configured. The service follows the existing non-auth service pattern; the current API Gateway does not validate JWTs.
