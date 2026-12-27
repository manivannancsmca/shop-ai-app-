# Search in all orders

`POST /api/admin/orders/search`

Finds orders by order number, tracking number, name, mobile, city, PIN code, product name or product number (SKU).
It is a `POST`, but it changes nothing. The address of a call is written into logs, and a name must not be there.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useOrders`, when the admin wrote a text) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `text` | Required, up to 100 characters. All words must fit, but the beginning of a word is enough |
| Body | `status` | A status of an order. `null` or missing: every status |
| Body | `page` | Required, 0 or more |
| Body | `size` | Required, 1 to 100 |
| Body | `from`, `to` | The days when the order was placed. Both are included, both can be missing |
| Body | `minPrice`, `maxPrice` | The total of the order. 0 or more, with at most 2 decimals. Both can be missing |
| Body | `sort` | `id`, `address.fullName`, `placedAt`, `total` or `status`. Without it, the newest order comes first |
| Body | `desc` | `true`: the biggest, the newest or the last letter first. It counts only with `sort` |

```json
{ "text": "test chips", "status": "CONFIRMED", "page": 0, "size": 20, "from": "2026-12-01", "to": "2026-12-31" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminOrderController
    participant S as OrderSearchService
    participant D as MySQL (orders)
    B->>C: POST /api/admin/orders/search
    C->>S: search(text, status, options, page, size)
    opt The text looks like an order number (KD-10007 or 10007)
        S->>D: Read this order
    end
    alt This order exists
        S->>S: Use only this order, or nothing if status, days or prices do not fit
    else Every other text
        S->>D: Is it a tracking number?
        opt No order found
            S->>D: Search the words in the column search_text
        end
        Note over S,D: Both searches stop at 1001 ids
    end
    alt "sort" is another column
        S-->>B: 400
    end
    S->>D: Read the orders of this page
    S-->>C: Orders, total and hasMore
    C-->>B: 200 with the page
```

`search_text` has the words of the name, mobile, city, PIN code and products. The order saves them when it is placed.

## Answer

`200 OK`. `total` is never more than 1000. `hasMore: true` means that there are more orders, but the search stopped.
Then `sort` also sorts only the newest 1000 of them.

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
  "total": 1,
  "hasMore": false
}
```

No special errors. A wrong `sort` gives a `400` without a `code`.

## Read the code

1. [AdminOrderController](../../../services/order-service/src/main/java/com/shop/order/api/AdminOrderController.java) `search`
2. [OrderSearchService](../../../services/order-service/src/main/java/com/shop/order/application/OrderSearchService.java) `search`, `findIds`
3. [MySqlOrderFinder](../../../services/order-service/src/main/java/com/shop/order/infrastructure/MySqlOrderFinder.java) `findByTrackingNumber`, `findByWords`
4. [OrderWords](../../../services/order-service/src/main/java/com/shop/order/domain/OrderWords.java) `split`, `toSearchText`
