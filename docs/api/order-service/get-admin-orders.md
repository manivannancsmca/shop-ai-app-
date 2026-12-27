# List all orders for the admin

`GET /api/admin/orders`

One page of the orders of all customers. The admin can choose a status, one customer, days and prices, and sort the list.
To search for a name or a product, use [POST /api/admin/orders/search](post-admin-orders-search.md).

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useOrders`), [CustomerPanel.jsx](../../../frontend/src/features/admin/CustomerPanel.jsx), [Details.jsx](../../../frontend/src/features/admin/dashboard/Details.jsx) (dashboard), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (the numbers in the bell) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

All of these are in the address, and all can be missing.

| Where | Name | Rule |
|---|---|---|
| Address | `status` | A status of an order, for example `CONFIRMED` for the orders to pack |
| Address | `customerId` | Only the orders of this customer |
| Address | `from`, `to` | The days when the order was placed, for example `2026-12-01`. Both days are included. A day starts at midnight in India |
| Address | `minPrice`, `maxPrice` | The total of the order. 0 or more, with at most 2 decimals. Both are included |
| Address | `sort` | `id`, `address.fullName`, `placedAt`, `total` or `status` |
| Address | `desc` | `true`: the biggest, the newest or the last letter first. Default `false`. It counts only with `sort` |
| Address | `page` | 0 or more, default 0 |
| Address | `size` | 1 to 100, default 20 |

Without `sort`, the newest order comes first. But with a `status`, the oldest one comes first, because it has waited
the longest.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminOrderController
    participant S as ShippingService
    participant D as MySQL (orders)
    B->>C: GET /api/admin/orders?status=CONFIRMED
    C->>S: listOrders(status, customer, options, page, size)
    alt "sort" is another column
        S-->>B: 400
    end
    S->>D: Read one page, and count all orders that fit
    S->>D: Read the products and the history of these orders
    S-->>C: Page
    C-->>B: 200 with the page
```

## Answer

`200 OK`. `total` next to `page` and `size` is the number of orders on all pages.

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
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

No special errors. A wrong `sort` gives a `400` without a `code`.

## Read the code

1. [AdminOrderController](../../../services/order-service/src/main/java/com/shop/order/api/AdminOrderController.java) `list`
2. [ShippingService](../../../services/order-service/src/main/java/com/shop/order/application/ShippingService.java) `listOrders`
3. [OrderRepository](../../../services/order-service/src/main/java/com/shop/order/application/OrderRepository.java) `search`
4. [ListOptions](../../../services/order-service/src/main/java/com/shop/order/application/ListOptions.java) `start`, `end`, `toSort`
