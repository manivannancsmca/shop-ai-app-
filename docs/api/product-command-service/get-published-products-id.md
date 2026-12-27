# Show one published product when Elasticsearch is down

`GET /api/published-products/{id}`

Gives one product from MySQL. `product-query-service` uses it for the product page when Elasticsearch does not answer.

| | |
|---|---|
| Who can call it | Everybody who can reach the service, without a token. But the gateway has no route to it, so a browser cannot call it |
| Called from | [HttpBackupProductClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpBackupProductClient.java) of `product-query-service`, for [GET /api/products/{id}](../product-query-service/get-products-id.md) |
| Service | `product-command-service` (8101), MySQL |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant Q as product-query-service
    participant C as PublishedProductController
    participant S as PublishedProductService
    participant D as MySQL (product_command)
    Note over Q: Elasticsearch did not answer
    Q->>C: GET /api/published-products/16
    C->>S: get(id)
    S->>D: Read the product
    alt No such product, or it is not PUBLISHED
        S-->>Q: 404 NOT_FOUND
    end
    S-->>C: Product
    C-->>Q: 200 with the product
```

## Answer

`200 OK`:

```json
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
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist, or it is a draft or retired |

## Read the code

1. [PublishedProductController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/PublishedProductController.java) `get`
2. [PublishedProductService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/PublishedProductService.java) `get`
3. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `getProduct` in `product-query-service`
