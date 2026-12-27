# List the stock for the admin

`GET /api/admin/stock`

One page of the stock list, with the real numbers. The admin can search, sort, and choose only the products that are
almost sold out or no longer sold.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminStockPage.jsx](../../../frontend/src/features/admin/AdminStockPage.jsx), [ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx) (Ask Kadai), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (the number in the bell) |
| Service | `inventory-service` (8104), MySQL |
| Limit | 120 calls per minute (route `stock`) |

## Request

All of these are in the address, and all can be missing.

| Where | Name | Rule |
|---|---|---|
| Address | `q` | Up to 200 characters. Every word must be in the name or the product number (SKU). A part of a word is enough |
| Address | `low` | `true`: only products with fewer than 5 free pieces. Default `false` |
| Address | `unsold` | `true`: only products that an admin retired. Default `false` |
| Address | `sort` | `name`, `available` or `reserved`. Without it: by name |
| Address | `desc` | `true`: the biggest number or the last letter first. Default `false`. It counts only with `sort` |
| Address | `page` | 0 or more, default 0 |
| Address | `size` | 1 to 100, default 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as StockAdminController
    participant S as StockService
    participant D as MySQL (stock_items)
    B->>C: GET /api/admin/stock?q=chips&low=true
    C->>S: listStock(text, low, unsold, options, page, size)
    alt "sort" is another column
        S-->>B: 400
    end
    S->>D: Read one page, and count all rows that fit
    S-->>C: Page
    C-->>B: 200 with the page
```

## Answer

`200 OK`. `available` can still be sold. `reserved` belongs to orders that are not shipped yet. `total` is the number of
products on all pages. `sold` is `false` if an admin retired the product.

```json
{
  "stock": [
    { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "available": 3, "reserved": 2, "sold": true }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

No special errors. A wrong `sort`, `page`, `size` or a too long `q` gives a `400` without a `code`.

## Read the code

1. [StockAdminController](../../../services/inventory-service/src/main/java/com/shop/inventory/api/StockAdminController.java) `list`
2. [StockService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockService.java) `listStock`
3. [StockFilter](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockFilter.java) `of`
4. [ListOptions](../../../services/inventory-service/src/main/java/com/shop/inventory/application/ListOptions.java) `toSort`
