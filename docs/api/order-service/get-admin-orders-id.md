# Show one order to the admin

`GET /api/admin/orders/{id}`

Gives one order of any customer, with the products, the address and the history.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useAdminOrder`). While the order waits for something, it asks again every 2 seconds |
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
    participant S as ShippingService
    participant D as MySQL (orders)
    B->>C: GET /api/admin/orders/10007
    C->>S: getOrder(id)
    S->>D: Read the order, its products and its history
    alt No such order
        S-->>B: 404 NOT_FOUND
    end
    S-->>C: Order
    C-->>B: 200 with the order
```

## Answer

`200 OK`:

```json
{
  "id": 10007,
  "orderNumber": "KD-10007",
  "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
  "status": "CONFIRMED",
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
    { "status": "CONFIRMED", "note": "Payment received. We are packing your order.", "changedAt": "2026-12-26T12:33:10Z" }
  ]
}
```

If the customer deleted the account, `fullName` is `Deleted customer` and the rest of the address is empty.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no order with this id |

## Read the code

1. [AdminOrderController](../../../services/order-service/src/main/java/com/shop/order/api/AdminOrderController.java) `get`
2. [ShippingService](../../../services/order-service/src/main/java/com/shop/order/application/ShippingService.java) `getOrder`, `findOrder`
3. [OrderResponse](../../../services/order-service/src/main/java/com/shop/order/api/OrderResponse.java) `from`
