# See how many checkouts failed

`GET /internal/checkouts`

The gateway counts the checkouts of the last 15 minutes, and how many failed. It counts here and not in
`order-service`, because the gateway also sees it when a service is too slow or does not run.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role SERVICE |
| Called from | [HttpStatusClient](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/HttpStatusClient.java) of `notification-service`, for [AlertJob](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertJob.java) |
| Service | `api-gateway` (8088), no database. The numbers are only in its memory |
| Limit | None. The gateway answers this call itself, so it has no route and no limit |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant N as notification-service (AlertJob)
    participant C as InternalCheckoutController
    participant K as CheckoutCounter (memory)
    Note over N: Every minute
    N->>C: GET /internal/checkouts
    C->>K: count()
    K->>K: Forget everything older than 15 minutes
    K-->>C: How many, and how many failed
    C-->>N: 200 with both numbers
    opt 3 or more failed, and this is more than 2 percent
        N->>N: Open an alert, and save an email for the admins
    end
```

How the numbers get there: `CheckoutCounter` looks at the final answer of these three calls. Each call counts as one.

- `POST /api/quotes`
- `POST /api/orders`
- `POST /api/payments/orders/{id}/start`

A status of 500 or higher, or no answer from the service, is a failed checkout. "Sold out" (`409`) is a normal answer.

## Answer

`200 OK`:

```json
{ "total": 120, "failed": 3 }
```

After a restart of the gateway, both numbers start at 0.

No special errors.

## Read the code

1. [InternalCheckoutController](../../../services/api-gateway/src/main/java/com/shop/gateway/InternalCheckoutController.java) `count`
2. [CheckoutCounter](../../../services/api-gateway/src/main/java/com/shop/gateway/CheckoutCounter.java) `filter`, `isCheckout`, `isServerError`, `count`
3. [SecurityConfig](../../../services/api-gateway/src/main/java/com/shop/gateway/SecurityConfig.java) `securityFilterChain`
4. [AlertJob](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertJob.java) `checkCheckouts` in `notification-service`
