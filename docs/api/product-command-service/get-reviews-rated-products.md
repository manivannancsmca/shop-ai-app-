# Find the products with at least some stars

`GET /api/reviews/rated-products`

Gives the ids of all products with an average of, for example, 4 stars or more. `product-query-service` needs it for the
star filter of the search, because the stars are not in Elasticsearch.

| | |
|---|---|
| Who can call it | Direct in the service: everybody, without a token. Through the gateway: everybody with a login |
| Called from | [HttpBackupProductClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpBackupProductClient.java) of `product-query-service`, for [GET /api/search/products](../product-query-service/get-search-products.md). The website does not call it |
| Service | `product-command-service` (8101), MySQL |
| Limit | None for `product-query-service`, it does not go through the gateway. Through the gateway 120 calls per minute (route `reviews`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?minRating=` | Required, 1 to 5 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant Q as product-query-service
    participant C as ReviewController
    participant S as ReviewService
    participant D as MySQL (product_command)
    Note over Q: A customer chose a star filter
    Q->>C: GET /api/reviews/rated-products?minRating=4
    C->>S: findRatedProducts(4)
    S->>D: Average of the VISIBLE reviews for each product
    S->>S: Keep the products with enough stars
    S-->>C: Product ids
    C-->>Q: 200 with the ids
```

The service compares the rounded average, because the customer sees this number: 3.96 counts as 4.0.
If this call fails, `product-query-service` answers `503` and asks the customer to remove the filter.

## Answer

`200 OK` with the ids of the products:

```json
[16, 34, 57]
```

No special errors.

## Read the code

1. [ReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ReviewController.java) `findRatedProducts`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `findRatedProducts`
3. [RatingSummary](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/RatingSummary.java): rounds the average to one digit
4. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `findAllowedProducts` in `product-query-service`
