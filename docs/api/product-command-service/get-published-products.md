# List published products when Elasticsearch is down

`GET /api/published-products`

A simple list from MySQL. `product-query-service` uses it when Elasticsearch does not answer. So customers can still look
at products and buy them, only the search is not so clever.

| | |
|---|---|
| Who can call it | Everybody who can reach the service, without a token. But the gateway has no route to it, so a browser cannot call it |
| Called from | [HttpBackupProductClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpBackupProductClient.java) of `product-query-service`, for [GET /api/search/products](../product-query-service/get-search-products.md) and [GET /api/search/brands](../product-query-service/get-search-brands.md) |
| Service | `product-command-service` (8101), MySQL |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?q=` | Optional. The whole text must be in the name, as one piece. Empty means: no filter |
| Address | `?category=` | Optional. The whole name of a category. Empty means: no filter |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant Q as product-query-service
    participant E as Elasticsearch
    participant C as PublishedProductController
    participant S as PublishedProductService
    participant D as MySQL (product_command)
    Q->>E: Search
    E--xQ: Error
    Note over Q: For the next 30 seconds it does not ask Elasticsearch again
    Q->>C: GET /api/published-products?q=chips&category=
    C->>S: find(text, category)
    S->>D: Read the published products with these filters, at most 100, sorted by name
    S-->>C: Products
    C-->>Q: 200 with the products
```

The other filters, the order and the pages come later: `product-query-service` does them with this list.
If Elasticsearch works but refuses one search (400), only this search uses the list and there is no pause.

## Answer

`200 OK`, sorted by name, at most 100 products:

```json
[
  {
    "id": 16,
    "sku": "CHIPS-1",
    "name": "Potato Chips",
    "description": "Thin and crispy, with a little salt.",
    "brand": "Test Brand",
    "categoryId": 12,
    "category": "Snacks & Chocolates",
    "price": 50.0000,
    "currency": "INR",
    "status": "PUBLISHED",
    "attributes": { "Pack": "150 g" },
    "photoId": null,
    "version": 4
  }
]
```

No special errors.

## Read the code

1. [PublishedProductController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/PublishedProductController.java) `find`
2. [PublishedProductService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/PublishedProductService.java) `find`
3. [ProductRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductRepository.java) `findPublished`
4. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `searchOrBackup`, `searchBackup` in `product-query-service`
