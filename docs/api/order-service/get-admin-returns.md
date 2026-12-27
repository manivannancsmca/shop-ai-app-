# List all returns for the admin

`GET /api/admin/returns`

One page of the returns of all customers. The admin can search, choose a status, days and prices, and sort the list.
The `version` in the answer is needed to accept, refuse or receive a return.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminReturnsPage.jsx](../../../frontend/src/features/admin/AdminReturnsPage.jsx), [ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx) (Ask Kadai), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (the numbers in the bell) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

All of these are in the address, and all can be missing.

| Where | Name | Rule |
|---|---|---|
| Address | `q` | Up to 200 characters. Every word must be in the product name, the reason or the tracking number. A part of a word is enough. A word can also be the number of a return or an order: `R-12`, `KD-10007` or only `12` |
| Address | `status` | `REQUESTED`, `ACCEPTED`, `REFUND_PENDING`, `REFUNDED` or `REFUSED` |
| Address | `from`, `to` | The days of the last change, not of the request. Both are included. A day starts at midnight in India |
| Address | `minPrice`, `maxPrice` | The money for the return. 0 or more, with at most 2 decimals. Both are included |
| Address | `sort` | `id`, `productName`, `updatedAt`, `refundAmount` or `status` |
| Address | `desc` | `true`: the biggest, the newest or the last letter first. Default `false`. It counts only with `sort` |
| Address | `page` | 0 or more, default 0 |
| Address | `size` | 1 to 100, default 20 |

Without `sort`, the newest return comes first. But with a `status`, the oldest one comes first, because it has waited
the longest.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminReturnController
    participant S as ReturnService
    participant D as MySQL (order_returns)
    B->>C: GET /api/admin/returns?status=REQUESTED
    C->>S: listAllReturns(text, status, options, page, size)
    alt "sort" is another column
        S-->>B: 400
    end
    S->>D: Read one page, and count all returns that fit
    S-->>C: Page
    C-->>B: 200 with the page
```

## Answer

`200 OK`. `total` is the number of returns on all pages.

```json
{
  "returns": [
    {
      "id": 12,
      "returnNumber": "R-12",
      "orderId": 10007,
      "productId": 16,
      "productName": "Potato Chips",
      "quantity": 2,
      "refundAmount": 100.00,
      "currency": "INR",
      "reason": "The bags are open.",
      "status": "REQUESTED",
      "answer": null,
      "courier": null,
      "trackingNumber": null,
      "damagedQuantity": 0,
      "requestedAt": "2026-12-28T15:00:00Z",
      "updatedAt": "2026-12-28T15:00:00Z",
      "version": 0
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

No special errors. A wrong `sort` gives a `400` without a `code`.

## Read the code

1. [AdminReturnController](../../../services/order-service/src/main/java/com/shop/order/api/AdminReturnController.java) `list`
2. [ReturnService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnService.java) `listAllReturns`
3. [ReturnFilter](../../../services/order-service/src/main/java/com/shop/order/application/ReturnFilter.java) `of`, `findNumber`
4. [ListOptions](../../../services/order-service/src/main/java/com/shop/order/application/ListOptions.java) `onTheseDays`, `withThesePrices`, `toSort`
