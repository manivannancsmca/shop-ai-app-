# Count a visit

`POST /api/visits`

The website says "somebody opened the shop" or "somebody looked at a product". We only add 1 to a number for this day.
We save no name, no address and no cookie. The admin sees the numbers in the
[sales report](get-admin-reports-sales.md).

| | |
|---|---|
| Who can call it | Everybody, also guests |
| Called from | [visits.js](../../../frontend/src/features/visits/visits.js) (`countStep`) |
| Service | `order-service` (8105), MySQL |
| Limit | 10 calls per minute (route `visits`), so nobody can make the numbers much too high |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `step` | Required: `VISIT`, `PRODUCT_VIEW` or `ADD_TO_CART` |
| Body | `source` | Required: `DIRECT`, `SEARCH`, `SOCIAL`, `EMAIL`, `ADS` or `OTHER` |

```json
{ "step": "PRODUCT_VIEW", "source": "SEARCH" }
```

The website finds out the source. Each browser tab sends each step only once.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as VisitController
    participant S as SalesReportService
    participant V as VisitRepository
    participant D as MySQL (orders)
    B->>C: POST /api/visits
    C->>S: countVisit(step, source)
    S->>V: addOne(today in India, step, source)
    V->>D: Add 1 in the table daily_visits, or make a new row with 1
    C-->>B: 204 No Content
```

MySQL adds 1 in one single step, so two visits at the same moment both count.

## Answer

`204 No Content`, without a body. The website ignores an error, because counting is not important for the customer.

No special errors.

## Read the code

1. [visits.js](../../../frontend/src/features/visits/visits.js) `countStep`, `findSource`
2. [VisitController](../../../services/order-service/src/main/java/com/shop/order/api/VisitController.java) `count`
3. [SalesReportService](../../../services/order-service/src/main/java/com/shop/order/application/SalesReportService.java) `countVisit`
4. [VisitRepository](../../../services/order-service/src/main/java/com/shop/order/application/VisitRepository.java) `addOne`
