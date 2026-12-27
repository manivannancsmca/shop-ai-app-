# Count the stuck orders

`GET /internal/orders/stuck`

Counts the orders that wait longer than 20 minutes for another service. `notification-service` asks every minute and
sends an email to the admins if there are any.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role `SERVICE` |
| Called from | [HttpStatusClient](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/HttpStatusClient.java) in `notification-service`, for its `AlertJob` |
| Service | `order-service` (8105), MySQL |
| Limit | None, it does not go through the gateway |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant N as notification-service
    participant C as InternalOrderController
    participant S as SagaHistoryService
    participant D as MySQL (orders)
    N->>C: GET /internal/orders/stuck
    C->>S: listStuck(page 0, size 1)
    S->>D: Find the stuck orders. Read only the first one, and count all
    S-->>C: Page with the number of all stuck orders
    C-->>N: 200 with the number
```

An order is stuck if nothing changed for 20 minutes (`order.stuck-after`) and one of these is true:

- It is `PLACED`, `STOCK_RESERVED` or `REFUND_PENDING`.
- It is `CANCELLED` or `REFUNDED`, and its products were reserved but never came back into the stock.

The admin sees the orders themselves with [GET /api/admin/orders/stuck](get-admin-orders-stuck.md).

## Answer

`200 OK`. 0 means that everything is fine.

```json
{ "count": 2 }
```

No special errors.

## Read the code

1. [InternalOrderController](../../../services/order-service/src/main/java/com/shop/order/api/InternalOrderController.java) `countStuck`
2. [SagaHistoryService](../../../services/order-service/src/main/java/com/shop/order/application/SagaHistoryService.java) `listStuck`
3. [OrderRepository](../../../services/order-service/src/main/java/com/shop/order/application/OrderRepository.java) `findStuck`
4. [AlertJob](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertJob.java) `checkStuckOrders` in `notification-service`
