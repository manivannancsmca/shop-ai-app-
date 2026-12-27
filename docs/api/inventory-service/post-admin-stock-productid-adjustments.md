# Add or remove pieces of a product

`POST /api/admin/stock/{productId}/adjustments`

An admin writes that pieces came or went, with the reason. It changes the free pieces, not the reserved ones.
Be careful: two equal calls change the stock two times.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [ChangeStock.jsx](../../../frontend/src/features/admin/ChangeStock.jsx), and the script [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) |
| Service | `inventory-service` (8104), MySQL |
| Limit | 120 calls per minute (route `stock`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `productId` | The id of the product |
| Body | `change` | Required, -100000 to 100000. For example 10 adds, -2 removes |
| Body | `reason` | Required: `NEW_DELIVERY`, `COUNT_CORRECTION` or `DAMAGED` |

The API also takes the reason `CUSTOMER_RETURN`, but this one is for our own code, when a returned product arrives.

```json
{ "change": 10, "reason": "NEW_DELIVERY" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as StockAdminController
    participant S as StockService
    participant D as MySQL
    B->>C: POST /api/admin/stock/16/adjustments
    C->>S: adjust(product, change, reason)
    S->>D: Read the stock row and lock it
    alt No such product
        S-->>B: 404 NOT_FOUND
    end
    S->>S: New number = available + change
    alt The new number is below 0
        S-->>B: 409 NOT_ENOUGH_STOCK
    end
    S->>D: Save the new number and a line in stock_movements, in one transaction
    S-->>C: Stock item
    C-->>B: 200 with the new numbers
```

Because of the lock, a customer who orders at the same moment waits a very short time and then sees the new number.

## Answer

`200 OK` with the new stock:

```json
{ "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "available": 35, "reserved": 2, "sold": true }
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no stock row for this product. It gets one when an admin publishes the product |
| 409 | `NOT_ENOUGH_STOCK` | You want to remove more pieces than are free |

## Read the code

1. [StockAdminController](../../../services/inventory-service/src/main/java/com/shop/inventory/api/StockAdminController.java) `adjust`
2. [StockService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockService.java) `adjust`
3. [StockItemRepository](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockItemRepository.java) `findAndLock`
4. [StockItem](../../../services/inventory-service/src/main/java/com/shop/inventory/domain/StockItem.java) `adjust`
