# Show customers how many pieces are left

`GET /api/stock`

Tells the website if some products are in stock, for texts like "Only 3 left". The number is never more than 10, because
nobody can buy more than 10. So other shops cannot see how many pieces we really have.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js), [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (order again), and `commerce-mcp-server` in [HttpProductClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpProductClient.java) (without the gateway) |
| Service | `inventory-service` (8104), MySQL |
| Limit | 120 calls per minute (route `stock`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `productIds` | Required, 1 to 100 ids, for example `?productIds=16,21` |

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as PublicStockController
    participant S as StockService
    participant D as MySQL (stock_items)
    B->>C: GET /api/stock?productIds=16,21
    C->>S: getStock(ids)
    S->>D: Read the rows of these products
    S-->>C: Stock items
    C->>C: Make every number at most 10
    C-->>B: 200 with the list
```

## Answer

`200 OK`. Each product is there at most once. A product that `inventory-service` does not know is missing in the list,
so find a product by its `productId` and not by its place.

```json
[
  { "productId": 16, "available": 10 },
  { "productId": 21, "available": 3 }
]
```

No special errors.

## Read the code

1. [PublicStockController](../../../services/inventory-service/src/main/java/com/shop/inventory/api/PublicStockController.java) `getStock`
2. [StockService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockService.java) `getStock`
3. [PublicStockResponse](../../../services/inventory-service/src/main/java/com/shop/inventory/api/PublicStockResponse.java) `from`
