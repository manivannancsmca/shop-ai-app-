# Show the sales of some days

`GET /api/admin/reports/sales`

All numbers for the dashboard and the sales report: money, orders, customers, visits and best sellers.
It also has the same numbers for the days before, so the admin sees if the shop is growing.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useSalesReport`), for the dashboard, the sales report, the charts of the orders and Ask Kadai |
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
    participant S as SalesReportService
    participant D as MySQL
    B->>C: GET /api/admin/reports/sales?from=2026-12-26&to=2026-12-27
    C->>S: create(from, to)
    alt The days are not valid
        S-->>B: 409 WRONG_PERIOD
    end
    S->>D: Read the orders and the visits of these days
    S->>D: Read the orders and the visits of the same number of days before
    S->>D: Which customers bought for the first time? (for both periods)
    S->>D: Read the 20 best sellers
    S->>S: Add everything up
    S-->>C: Report
    C-->>B: 200 with the report
```

## Answer

`200 OK`:

```json
{
  "from": "2026-12-26",
  "to": "2026-12-27",
  "currency": "INR",
  "totals": {
    "revenue": 250.00, "orders": 3, "purchases": 2, "averageOrder": 125.00, "customers": 2, "newCustomers": 1,
    "visits": 40, "productViews": 25, "cartVisits": 8
  },
  "previous": {
    "revenue": 100.00, "orders": 1, "purchases": 1, "averageOrder": 100.00, "customers": 1, "newCustomers": 1,
    "visits": 30, "productViews": 12, "cartVisits": 3
  },
  "days": [
    { "day": "2026-12-26", "revenue": 250.00, "orders": 2, "purchases": 2, "customers": 2 },
    { "day": "2026-12-27", "revenue": 0, "orders": 1, "purchases": 0, "customers": 0 }
  ],
  "statuses": { "CONFIRMED": 1, "DELIVERED": 1, "CANCELLED": 1 },
  "sources": { "DIRECT": 30, "SEARCH": 10 },
  "bestSellers": [
    { "productId": 16, "name": "Potato Chips", "quantity": 5, "revenue": 250.00 }
  ]
}
```

| Field | What it means |
|---|---|
| `orders` | All orders that were placed in these days, also the cancelled ones |
| `revenue`, `purchases`, `averageOrder`, `customers` | Only orders that are paid now: `CONFIRMED`, `PACKED`, `SHIPPED` or `DELIVERED`. After a refund of the whole order, it does not count any more |
| `newCustomers` | Customers whose first paid order is in these days |
| `visits`, `productViews`, `cartVisits` | From [POST /api/visits](post-visits.md). `cartVisits`: something went into the cart |
| `days` | Every day, also a day without an order |
| `statuses`, `sources` | How many orders have each status, and where the visits came from. A value with 0 is missing |
| `bestSellers` | At most 20. `revenue` is the price before a coupon |

| Status | Code | When |
|---|---|---|
| 409 | `WRONG_PERIOD` | `to` is before `from`, or there are more than 366 days |

## Read the code

1. [AdminReportController](../../../services/order-service/src/main/java/com/shop/order/api/AdminReportController.java) `getSales`
2. [SalesReportService](../../../services/order-service/src/main/java/com/shop/order/application/SalesReportService.java) `create`, `addUp`, `groupByDay`
3. [SalesRepository](../../../services/order-service/src/main/java/com/shop/order/application/SalesRepository.java) `findOrders`, `findBestSellers`, `findNewCustomers`
4. [VisitRepository](../../../services/order-service/src/main/java/com/shop/order/application/VisitRepository.java) `count`
5. [ReportPeriod](../../../services/order-service/src/main/java/com/shop/order/application/ReportPeriod.java) `check`
