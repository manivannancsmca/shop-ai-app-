# Show what the services did for an order

`GET /api/admin/orders/{id}/saga`

Many services work on one order, and they talk with events. This is called a *saga*. Here the admin sees all events of
one order, and what the order waits for now. The customer never sees this.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [SagaHistory.jsx](../../../frontend/src/features/admin/SagaHistory.jsx) ("Behind the scenes"). While the order waits, it asks again every 2 seconds |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the order, for example 10007 for `KD-10007` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminOrderController
    participant S as SagaHistoryService
    participant D as MySQL
    B->>C: GET /api/admin/orders/10007/saga
    C->>S: getSaga(id)
    S->>D: Read the order
    alt No such order
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Read its events from saga_event, the oldest first
    S->>S: What does the order wait for, and is it more than 20 minutes?
    S-->>C: Saga
    C-->>B: 200 with the events
```

`order-service` saves its own events in the table `saga_event`, and also the events that it receives from
`inventory-service` and `payment-service`. So it asks no other service here.

## Answer

`200 OK`:

```json
{
  "waitingFor": "PAYMENT",
  "waitingSince": "2026-12-26T12:30:02Z",
  "stuck": false,
  "events": [
    {
      "service": "order-service",
      "eventType": "OrderPlaced",
      "note": null,
      "returnId": null,
      "occurredAt": "2026-12-26T12:30:00Z",
      "savedAt": "2026-12-26T12:30:00Z"
    },
    {
      "service": "inventory-service",
      "eventType": "StockReserved",
      "note": null,
      "returnId": null,
      "occurredAt": "2026-12-26T12:30:01Z",
      "savedAt": "2026-12-26T12:30:02Z"
    }
  ]
}
```

| `waitingFor` | What must happen next |
|---|---|
| `STOCK` | `inventory-service` must reserve the products |
| `PAYMENT` | The customer must pay |
| `REFUND` | `payment-service` must send the money back |
| `STOCK_BACK` | The order is cancelled, and `inventory-service` must put the products back |
| `null` | No service has to do something. `waitingSince` is `null` too |

`occurredAt` is the time in the service that sent the event, `savedAt` is the time when `order-service` saved it.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no order with this id |

## Read the code

1. [AdminOrderController](../../../services/order-service/src/main/java/com/shop/order/api/AdminOrderController.java) `getSaga`
2. [SagaHistoryService](../../../services/order-service/src/main/java/com/shop/order/application/SagaHistoryService.java) `getSaga`, `findWaitingFor`
3. [OrderSagaService](../../../services/order-service/src/main/java/com/shop/order/application/OrderSagaService.java) `saveInHistory` (events from other services)
4. [OrderEventService](../../../services/order-service/src/main/java/com/shop/order/application/OrderEventService.java) `saveInOutbox` (our own events)
