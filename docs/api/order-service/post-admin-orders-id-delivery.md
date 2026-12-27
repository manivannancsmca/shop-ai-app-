# Mark an order as delivered

`POST /api/admin/orders/{id}/delivery`

The admin says that the customer has the parcel. This is the last status of a normal order.
From this moment, the customer has 10 days to ask for a [return](post-orders-orderid-returns.md).

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminOrderPage.jsx](../../../frontend/src/features/admin/AdminOrderPage.jsx) (`DeliveredButton`) |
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
    B->>C: POST /api/admin/orders/10007/delivery
    C->>S: markDelivered(id)
    S->>D: Read the order
    alt No such order
        S-->>B: 404 NOT_FOUND
    else The status is not SHIPPED
        S-->>B: 409 WRONG_ORDER_STATUS
    end
    S->>D: Save the status DELIVERED and the event OrderDelivered, in one transaction
    alt Somebody else changed the order at the same moment
        S-->>B: 409 STALE_VERSION
    end
    S-->>C: Order
    C-->>B: 200 with the order
```

## Answer

`200 OK` with the changed order:

```json
{
  "id": 10007,
  "orderNumber": "KD-10007",
  "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
  "status": "DELIVERED",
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
  "courier": "Blue Dart",
  "trackingNumber": "BD-1001",
  "progress": [
    { "status": "PLACED", "note": "We received your order.", "changedAt": "2026-12-26T12:30:00Z" },
    { "status": "STOCK_RESERVED", "note": "Your items are set aside for you.", "changedAt": "2026-12-26T12:30:02Z" },
    { "status": "CONFIRMED", "note": "Payment received. We are packing your order.", "changedAt": "2026-12-26T12:33:10Z" },
    { "status": "PACKED", "note": "Your order is packed. We send it soon.", "changedAt": "2026-12-27T04:10:00Z" },
    { "status": "SHIPPED", "note": "Your order is on its way with Blue Dart.", "changedAt": "2026-12-27T06:00:00Z" },
    { "status": "DELIVERED", "note": "Your order was delivered.", "changedAt": "2026-12-28T09:20:00Z" }
  ]
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no order with this id |
| 409 | `WRONG_ORDER_STATUS` | The order is not sent yet, or it is already delivered or cancelled |
| 409 | `STALE_VERSION` | Somebody else changed the order at the same moment |

## After the answer

`product-command-service` reads `OrderDelivered` and saves that this customer bought these products. Now the customer may
write a review. `notification-service` writes a message and an email. See [Events](../events.md).

## Read the code

1. [AdminOrderController](../../../services/order-service/src/main/java/com/shop/order/api/AdminOrderController.java) `deliver`
2. [ShippingService](../../../services/order-service/src/main/java/com/shop/order/application/ShippingService.java) `markDelivered`, `findOrder`
3. [Order](../../../services/order-service/src/main/java/com/shop/order/domain/Order.java) `markDelivered`
4. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `orderDelivered` in `product-command-service`
