# Show the last changes of the stock

`GET /api/admin/stock/movements`

Gives the last 20 changes, the newest first. A change comes from an admin, or from a returned product that we can sell
again. Orders are not in this list.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminStockPage.jsx](../../../frontend/src/features/admin/AdminStockPage.jsx) ("Recent changes") |
| Service | `inventory-service` (8104), MySQL |
| Limit | 120 calls per minute (route `stock`) |

## Request

Nothing. It is always the last 20 changes, there are no pages.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as StockAdminController
    participant S as StockService
    participant D as MySQL
    B->>C: GET /api/admin/stock/movements
    C->>S: recentMovements()
    S->>D: Read the last 20 rows of stock_movements, with their products
    S-->>C: Movements
    C-->>B: 200 with the list
```

## Answer

`200 OK`. `reason` is `NEW_DELIVERY`, `COUNT_CORRECTION`, `DAMAGED` or `CUSTOMER_RETURN`.

```json
[
  { "productId": 16, "name": "Potato Chips", "change": 1, "reason": "CUSTOMER_RETURN", "createdAt": "2026-12-27T12:30:00Z" },
  { "productId": 16, "name": "Potato Chips", "change": -2, "reason": "DAMAGED", "createdAt": "2026-12-27T09:15:00Z" }
]
```

No special errors.

## Read the code

1. [StockAdminController](../../../services/inventory-service/src/main/java/com/shop/inventory/api/StockAdminController.java) `recentMovements`
2. [StockService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockService.java) `recentMovements`, `adjust`
3. [ReservationService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/ReservationService.java) `takeBackStock` (saves the changes of returned products)
