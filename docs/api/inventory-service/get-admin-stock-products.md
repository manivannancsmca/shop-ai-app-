# Show the stock of some products to the admin

`GET /api/admin/stock/products`

Gives the real stock numbers for the products that are on one page of the admin product list. The products come from
`product-command-service` and the stock from here, and the browser puts them together.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminProductsPage.jsx](../../../frontend/src/features/admin/AdminProductsPage.jsx), and the script [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) |
| Service | `inventory-service` (8104), MySQL |
| Limit | 120 calls per minute (route `stock`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `productIds` | Required, 1 to 100 ids, for example `?productIds=16,21` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as StockAdminController
    participant S as StockService
    participant D as MySQL (stock_items)
    B->>C: GET /api/admin/stock/products?productIds=16,21
    C->>S: getStock(ids)
    S->>D: Read the rows of these products
    S-->>C: Stock items
    C-->>B: 200 with the list
```

## Answer

`200 OK` with a list, without pages. A draft that was never published has no stock row, so it is missing in the list.
A new product can be missing for a moment too, until its event arrives.

```json
[
  { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "available": 25, "reserved": 2, "sold": true },
  { "productId": 21, "sku": "TEA-1", "name": "Green Tea", "available": 0, "reserved": 0, "sold": false }
]
```

No special errors.

## Read the code

1. [StockAdminController](../../../services/inventory-service/src/main/java/com/shop/inventory/api/StockAdminController.java) `forProducts`
2. [StockService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockService.java) `getStock`
3. [ProductEventListener](../../../services/inventory-service/src/main/java/com/shop/inventory/infrastructure/ProductEventListener.java) `onProductEvent` (makes the stock row of a new product)
