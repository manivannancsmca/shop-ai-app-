# List the orders that are stuck

`GET /api/admin/orders/stuck`

Shows orders that wait for another service for more than 20 minutes, for example because it is not running.
The order that waits the longest comes first.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useOrders`), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (the number in the bell) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `page` | 0 or more, default 0 |
| Address | `size` | 1 to 100, default 20 |

This list has no search, no days and no `sort`.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminOrderController
    participant S as SagaHistoryService
    participant D as MySQL
    B->>C: GET /api/admin/orders/stuck
    C->>S: listStuck(page, size)
    S->>D: Read orders with an open step and no change for 20 minutes (tables orders and saga_event)
    S->>D: Read their products and their history
    S-->>C: Page
    C-->>B: 200 with the page
```

An order has an open step if one of these is true:

| Status | It waits for |
|---|---|
| `PLACED` | `inventory-service`, to reserve the stock |
| `STOCK_RESERVED` | The payment |
| `REFUND_PENDING` | `payment-service`, to send the money back |
| `CANCELLED` or `REFUNDED`, with the event `StockReserved` but without `StockReleased` | `inventory-service`, to put the pieces back |

An order without a payment is normally cancelled after 15 minutes. So a healthy shop has nothing in this list.

## Answer

`200 OK`, in the same form as [GET /api/admin/orders](get-admin-orders.md). Why an order waits is not in the answer.
For that, use [GET /api/admin/orders/{id}/saga](get-admin-orders-id-saga.md).

```json
{
  "orders": [
    {
      "id": 10007,
      "orderNumber": "KD-10007",
      "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "status": "STOCK_RESERVED",
      "items": [
        { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 2, "couponApplies": false }
      ],
      "address": { "fullName": "Test Customer", "mobile": "9000000000", "street": "1 Test Street", "city": "Chennai", "pinCode": "600001" },
      "deliveryTime": null,
      "couponCode": null,
      "discount": 0.00,
      "total": 100.00,
      "currency": "INR",
      "placedAt": "2026-12-26T12:30:00Z",
      "courier": null,
      "trackingNumber": null,
      "progress": [
        { "status": "PLACED", "note": "We received your order.", "changedAt": "2026-12-26T12:30:00Z" },
        { "status": "STOCK_RESERVED", "note": "Your items are set aside for you.", "changedAt": "2026-12-26T12:30:02Z" }
      ]
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

No special errors.

`notification-service` uses the same rules to warn the admins, with
[GET /internal/orders/stuck](get-internal-orders-stuck.md).

## Read the code

1. [AdminOrderController](../../../services/order-service/src/main/java/com/shop/order/api/AdminOrderController.java) `listStuck`
2. [SagaHistoryService](../../../services/order-service/src/main/java/com/shop/order/application/SagaHistoryService.java) `listStuck`
3. [OrderRepository](../../../services/order-service/src/main/java/com/shop/order/application/OrderRepository.java) `findStuck`
