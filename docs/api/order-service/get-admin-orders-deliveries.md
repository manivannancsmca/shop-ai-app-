# List the orders of one delivery time

`GET /api/admin/orders/deliveries`

Shows what our own team brings on one day at one delivery time. Cancelled orders are not in the list.
The admin comes here from the page "Delivery times".

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useOrders`) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `windowId` | Required, the id of the delivery time, see [GET /api/admin/delivery-times](get-admin-delivery-times.md) |
| Address | `day` | Required, for example `2026-12-29` |
| Address | `page` | 0 or more, default 0 |
| Address | `size` | 1 to 100, default 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminOrderController
    participant S as ShippingService
    participant D as MySQL (orders)
    B->>C: GET /api/admin/orders/deliveries?windowId=3&day=2026-12-29
    C->>S: listDeliveries(window, day, page, size)
    S->>D: Read the orders of this time, but not CANCELLED, REFUND_PENDING or REFUNDED
    S->>D: Read their products and their history
    S-->>C: Page
    C-->>B: 200 with the page
```

## Answer

`200 OK`, the oldest order first. An unknown `windowId` gives an empty list and no 404.

```json
{
  "orders": [
    {
      "id": 10007,
      "orderNumber": "KD-10007",
      "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "status": "CONFIRMED",
      "items": [
        { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 2, "couponApplies": false }
      ],
      "address": { "fullName": "Test Customer", "mobile": "9000000000", "street": "1 Test Street", "city": "Chennai", "pinCode": "600001" },
      "deliveryTime": "Tuesday, 29 December, 10 am to 1 pm",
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
        { "status": "CONFIRMED", "note": "Payment received. We are packing your order.", "changedAt": "2026-12-26T12:33:10Z" }
      ]
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

No special errors.

## Read the code

1. [AdminOrderController](../../../services/order-service/src/main/java/com/shop/order/api/AdminOrderController.java) `listDeliveries`
2. [ShippingService](../../../services/order-service/src/main/java/com/shop/order/application/ShippingService.java) `listDeliveries`
3. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `CANCELLED` (the statuses that do not count)
