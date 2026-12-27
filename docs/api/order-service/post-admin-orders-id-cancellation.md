# Cancel an order as the admin

`POST /api/admin/orders/{id}/cancellation`

Cancels the order of a customer. If it is paid, `payment-service` sends all the money back, a moment later.
An order that is already sent cannot be cancelled, and a cancelled order cannot be opened again.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminOrderPage.jsx](../../../frontend/src/features/admin/AdminOrderPage.jsx) (`CancelButton`) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the order, for example 10007 for `KD-10007` |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminOrderController
    participant S as ShippingService
    participant D as MySQL (orders)
    B->>C: POST /api/admin/orders/10007/cancellation
    C->>S: cancel(id)
    S->>D: Read the order
    alt No such order
        S-->>B: 404 NOT_FOUND
    end
    alt Paid, but still here (CONFIRMED or PACKED)
        S->>S: New status REFUND_PENDING
    else Not paid (PLACED or STOCK_RESERVED)
        S->>S: New status CANCELLED
    else Every other status
        S-->>B: 409 ORDER_CANNOT_BE_CANCELLED
    end
    S->>D: Save the order and the event OrderCancelled, in one transaction
    alt Somebody else changed the order at the same moment
        S-->>B: 409 STALE_VERSION
    end
    S-->>C: Order
    C-->>B: 200 with the order
```

## Answer

`200 OK` with the changed order. This one was paid:

```json
{
  "id": 10007,
  "orderNumber": "KD-10007",
  "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
  "status": "REFUND_PENDING",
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
    { "status": "STOCK_RESERVED", "note": "Your items are set aside for you.", "changedAt": "2026-12-26T12:30:02Z" },
    { "status": "CONFIRMED", "note": "Payment received. We are packing your order.", "changedAt": "2026-12-26T12:33:10Z" },
    { "status": "REFUND_PENDING", "note": "The shop cancelled your order. We are sending your money back.", "changedAt": "2026-12-27T04:15:00Z" }
  ]
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no order with this id |
| 409 | `ORDER_CANNOT_BE_CANCELLED` | The order is already sent, delivered or cancelled |
| 409 | `STALE_VERSION` | Somebody else changed the order at the same moment, for example the payment arrived |

## After the answer

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant O as order-service
    participant K as Kafka
    participant I as inventory-service
    participant P as payment-service
    participant N as notification-service
    O->>K: OrderCancelled
    par
        K->>N: Message and email to the customer
    and
        K->>I: Put the reserved pieces back
        opt Something was reserved
            I->>K: StockReleased
            K->>O: Write it in the history
        end
    and
        K->>P: Stop the payment, or ask for a refund
        opt The order was paid
            P->>P: A job sends the money back, every 10 seconds until it works
            P->>K: RefundCompleted
            K->>O: The order is now REFUNDED
            K->>N: Another message and email to the customer
        end
    end
```

See [Events](../events.md) for all events.

## Read the code

1. [AdminOrderController](../../../services/order-service/src/main/java/com/shop/order/api/AdminOrderController.java) `cancel`
2. [ShippingService](../../../services/order-service/src/main/java/com/shop/order/application/ShippingService.java) `cancel`, `findOrder`
3. [Order](../../../services/order-service/src/main/java/com/shop/order/domain/Order.java) `cancel`
4. [ReservationService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/ReservationService.java) `releaseStock` in `inventory-service`
5. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `orderCancelled` in `payment-service`
6. [OrderSagaService](../../../services/order-service/src/main/java/com/shop/order/application/OrderSagaService.java) `refundCompleted`, `stockReleased`
