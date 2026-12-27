# Show which products came back

`GET /api/admin/reports/returns`

Counts the returns of some days: how many customers asked, which products came back, how many pieces were damaged, and
how much money went back.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useReturnReport`), for [AdminReturnReportPage.jsx](../../../frontend/src/features/admin/AdminReturnReportPage.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `from` | Required, the first day, for example `2026-12-26` |
| Address | `to` | Required, the last day. It is included. At most 366 days together |

A day starts at midnight in India.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminReportController
    participant S as ReturnReportService
    participant D as MySQL (order_returns)
    B->>C: GET /api/admin/reports/returns?from=2026-12-01&to=2026-12-31
    C->>S: create(from, to)
    alt The days are not valid
        S-->>B: 409 WRONG_PERIOD
    end
    S->>D: Add up the refunded returns of each product
    S->>D: Count the requested and the refused returns
    S->>S: Add up all products
    S-->>C: Report
    C-->>B: 200 with the report
```

## Answer

`200 OK`:

```json
{
  "from": "2026-12-01",
  "to": "2026-12-31",
  "currency": "INR",
  "requested": 4,
  "refused": 1,
  "refunded": 2,
  "pieces": 3,
  "damagedPieces": 1,
  "refundedMoney": 220.00,
  "products": [
    { "productId": 16, "name": "Potato Chips", "returns": 1, "pieces": 2, "damagedPieces": 1, "refundedMoney": 100.00 },
    { "productId": 21, "name": "Green Tea", "returns": 1, "pieces": 1, "damagedPieces": 0, "refundedMoney": 120.00 }
  ]
}
```

| Field | What it means |
|---|---|
| `requested` | Returns that customers asked for in these days. A return that the customer cancelled is deleted, so it does not count |
| `refused` | Returns that we refused in these days |
| `refunded` and all fields after it | Only returns where the money went back in these days |
| `products` | At most 20, the product with the most pieces first. The sums above it count all products |

| Status | Code | When |
|---|---|---|
| 409 | `WRONG_PERIOD` | `to` is before `from`, or there are more than 366 days |

## Read the code

1. [AdminReportController](../../../services/order-service/src/main/java/com/shop/order/api/AdminReportController.java) `getReturns`
2. [ReturnReportService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnReportService.java) `create`
3. [OrderReturnRepository](../../../services/order-service/src/main/java/com/shop/order/application/OrderReturnRepository.java) `countProducts`, `countRequested`, `countChanged`
4. [ReportPeriod](../../../services/order-service/src/main/java/com/shop/order/application/ReportPeriod.java) `check`
