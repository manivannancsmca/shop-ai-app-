# Cancel my order

`POST /api/orders/{id}/cancellation`

The customer cancels an order. This works until the parcel is on its way. If the order is already paid, the customer
gets the money back a moment later.

| | |
|---|---|
| Who can call it | A customer, with the token of the browser. An AI application cannot cancel |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useCancelOrder`), for the page of the order |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the order, a number |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as OrderController
    participant O as OrderService
    participant D as MySQL (orders)
    B->>C: POST /api/orders/10007/cancellation
    C->>O: cancelOrder(customer, id)
    O->>D: Read the order with this id and this customer
    alt No such order
        O-->>B: 404 NOT_FOUND
    end
    alt Paid (CONFIRMED or PACKED)
        O->>O: The new status is REFUND_PENDING
    else Not paid (PLACED or STOCK_RESERVED)
        O->>O: The new status is CANCELLED
    else Every other status
        O-->>B: 409 ORDER_CANNOT_BE_CANCELLED
    end
    O->>D: Save the order and the event OrderCancelled, in one transaction
    alt The order was changed at the same moment
        O-->>B: 409 STALE_VERSION
    end
    O-->>C: Order
    C-->>B: 200 with the order
```

Two changes at the same moment are possible, for example "cancel" and "the admin ships it". The order has a version
number in MySQL, so only the first change is saved.

## Answer

`200 OK` with the whole order. `status` is `CANCELLED`, or `REFUND_PENDING` if the customer had paid.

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
  "placedAt": "2026-12-27T12:30:00Z",
  "courier": null,
  "trackingNumber": null,
  "progress": [
    { "status": "PLACED", "note": "We received your order.", "changedAt": "2026-12-27T12:30:00Z" },
    { "status": "STOCK_RESERVED", "note": "Your items are set aside for you.", "changedAt": "2026-12-27T12:30:02Z" },
    { "status": "CONFIRMED", "note": "Payment received. We are packing your order.", "changedAt": "2026-12-27T12:32:00Z" },
    { "status": "REFUND_PENDING", "note": "You cancelled the order. We are sending your money back.", "changedAt": "2026-12-27T12:40:00Z" }
  ]
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The order does not exist, or it belongs to somebody else |
| 409 | `ORDER_CANNOT_BE_CANCELLED` | The order is shipped, delivered or already cancelled. So a second click gets this error too |
| 409 | `STALE_VERSION` | Somebody or another service changed the order at the same moment |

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
        K->>N: The customer gets a message and an email
    and
        K->>I: Put the reserved products back
        opt Something was reserved
            I->>K: StockReleased
        end
    and
        K->>P: Stop the payment, or ask for a refund if it is paid
        opt It was paid
            P->>K: RefundCompleted, when the money is back
            K->>O: The order is now REFUNDED
        end
    end
```

See [Events](../events.md) for all events.

## Read the code

1. [OrderController](../../../services/order-service/src/main/java/com/shop/order/api/OrderController.java) `cancel`
2. [OrderService](../../../services/order-service/src/main/java/com/shop/order/application/OrderService.java) `cancelOrder`
3. [Order](../../../services/order-service/src/main/java/com/shop/order/domain/Order.java) `cancel`
4. [OrderEventService](../../../services/order-service/src/main/java/com/shop/order/application/OrderEventService.java) `saveEvent`
5. [ReservationService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/ReservationService.java) `releaseStock` in `inventory-service`
6. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `orderCancelled` in `payment-service`
