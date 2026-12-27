# Place an order

`POST /api/orders`

Makes an order from an offer (a *quote*) that the customer accepted. The answer comes at once, but the order is not
finished then: the stock is reserved a moment later, with events.

| | |
|---|---|
| Who can call it | A customer, with the token of the browser. An AI application cannot order |
| Called from | [CheckoutForm.jsx](../../../frontend/src/features/orders/CheckoutForm.jsx), [PreparedOrder.jsx](../../../frontend/src/features/orders/PreparedOrder.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Header | `Idempotency-Key` | Required, up to 100 characters. The browser sends the same key when the customer clicks twice |
| Body | `quoteId` | Required, up to 36 characters. It comes from [POST /api/quotes](post-quotes.md) |

```json
{ "quoteId": "5b0c1f0e-6a55-4c1b-9d0e-2f6f2a1f7c11" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as OrderController
    participant O as OrderService
    participant D as MySQL (orders)
    B->>C: POST /api/orders
    C->>O: placeOrder(customer, quote, key)
    O->>D: Read the quote of this customer and lock it
    alt No such quote
        O-->>B: 404 NOT_FOUND
    end
    opt The quote has a coupon or a delivery time
        O->>D: Lock the coupon, then the delivery time
    end
    O->>D: Is there already an order from this quote?
    alt Yes, with the same key (a second click)
        O-->>B: 202 with the first order
    else Yes, with another key
        O-->>B: 409 QUOTE_ALREADY_USED
    end
    alt The key belongs to another order
        O-->>B: 409 IDEMPOTENCY_KEY_ALREADY_USED
    else The quote is too old
        O-->>B: 409 QUOTE_EXPIRED
    end
    O->>O: Check the coupon and the delivery time again
    alt One of them is not possible any more
        O-->>B: 409 with the reason
    end
    O->>D: Save the order (PLACED) and the event OrderPlaced, in one transaction
    O-->>C: Order
    C-->>B: 202 Accepted with the order
```

## Answer

`202 Accepted` means: we have the order, but we still work on it. The browser asks
[GET /api/orders/{id}](get-orders-id.md) for the progress.

```json
{
  "id": 10007,
  "orderNumber": "KD-10007",
  "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
  "status": "PLACED",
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
    { "status": "PLACED", "note": "We received your order.", "changedAt": "2026-12-27T12:30:00Z" }
  ]
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The quote does not exist, or it belongs to somebody else |
| 409 | `QUOTE_ALREADY_USED` | There is an order from this quote, with another key |
| 409 | `IDEMPOTENCY_KEY_ALREADY_USED` | The key was used for another order |
| 409 | `QUOTE_EXPIRED` | The quote is too old |
| 409 | `COUPON_NOT_VALID`, `COUPON_ALREADY_USED`, `COUPON_USED_UP` | The coupon was fine for the quote, but not now |
| 409 | `DELIVERY_TIME_NOT_POSSIBLE`, `DELIVERY_TIME_FULL` | The delivery time was fine for the quote, but not now |

## After the answer

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant O as order-service
    participant K as Kafka
    participant I as inventory-service
    participant P as payment-service
    participant X as cart and notification
    O->>K: OrderPlaced
    par
        K->>X: The cart removes the ordered products, the customer gets an email
    and
        K->>I: Is there enough stock for every product?
    end
    alt Enough stock
        I->>K: StockReserved
        K->>O: The order is now STOCK_RESERVED
        K->>P: Save a payment. The customer can pay now
    else Not enough
        I->>K: StockRejected
        K->>O: The order is now CANCELLED
    end
```

If nobody pays in 15 minutes, `OrderTimeoutJob` cancels the order and the stock comes back.
See [Events](../events.md) for all events.

## Read the code

1. [OrderController](../../../services/order-service/src/main/java/com/shop/order/api/OrderController.java) `place`
2. [OrderService](../../../services/order-service/src/main/java/com/shop/order/application/OrderService.java) `placeOrder`
3. [OrderEventService](../../../services/order-service/src/main/java/com/shop/order/application/OrderEventService.java) `saveEvent`
4. [ReservationService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/ReservationService.java) `reserveStock` in `inventory-service`
5. [OrderSagaService](../../../services/order-service/src/main/java/com/shop/order/application/OrderSagaService.java) `stockReserved`, `stockRejected`
