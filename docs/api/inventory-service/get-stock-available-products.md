# List all products that are in stock

`GET /api/stock/available-products`

Gives the ids of all products with at least 1 free piece. `product-query-service` needs them for the filter
"In stock" of the search, because the stock is not in Elasticsearch.

| | |
|---|---|
| Who can call it | Everybody who can reach the service, without a token. But the gateway has no route for it, so a browser cannot |
| Called from | `product-query-service` in [HttpStockClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpStockClient.java), for [GET /api/search/products](../product-query-service/get-search-products.md) |
| Service | `inventory-service` (8104), MySQL |
| Limit | None, it does not go through the gateway |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant Q as product-query-service
    participant C as PublicStockController
    participant S as StockService
    participant D as MySQL (stock_items)
    Q->>C: GET /api/stock/available-products
    C->>S: findProductsInStock()
    S->>D: Read the ids of all rows with available greater than 0
    S-->>C: Ids
    C-->>Q: 200 with the ids
    Q->>Q: Search only in these products
```

The list can also have a product that the shop does not sell any more, if there are still pieces of it. This does no
harm, because the search does not show such products.

## Answer

`200 OK` with a list of numbers. There are no pages.

```json
[16, 21, 34]
```

No special errors. If `inventory-service` does not answer, `product-query-service` tells the customer to remove the
filter.

## Read the code

1. [PublicStockController](../../../services/inventory-service/src/main/java/com/shop/inventory/api/PublicStockController.java) `findProductsInStock`
2. [StockItemRepository](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockItemRepository.java) `findProductsInStock`
3. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `findAllowedProducts` in `product-query-service`
