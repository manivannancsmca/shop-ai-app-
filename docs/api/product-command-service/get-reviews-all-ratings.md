# Get the stars of all products

`GET /api/reviews/all-ratings`

Gives the average for every product that has reviews. `product-query-service` needs it for the order "Best rated",
because the stars are not in Elasticsearch.

| | |
|---|---|
| Who can call it | Direct in the service: everybody, without a token. Through the gateway: everybody with a login |
| Called from | [HttpBackupProductClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpBackupProductClient.java) of `product-query-service`, for [GET /api/search/products](../product-query-service/get-search-products.md). The website does not call it |
| Service | `product-command-service` (8101), MySQL |
| Limit | None for `product-query-service`, it does not go through the gateway. Through the gateway 120 calls per minute (route `reviews`) |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant Q as product-query-service
    participant C as ReviewController
    participant S as ReviewService
    participant D as MySQL (product_command)
    Note over Q: A customer wants the order "Best rated"
    Q->>C: GET /api/reviews/all-ratings
    C->>S: getAllRatings()
    S->>D: Average and number of the VISIBLE reviews for each product
    S-->>C: Ratings
    C-->>Q: 200 with the ratings
```

If this call fails, `product-query-service` answers `503` and asks the customer to choose another order.

## Answer

`200 OK`. A product without reviews is missing. There are no pages.

```json
[
  { "productId": 16, "averageRating": 4.3, "reviewCount": 3 },
  { "productId": 21, "averageRating": 3.5, "reviewCount": 2 }
]
```

No special errors.

## Read the code

1. [ReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ReviewController.java) `getAllRatings`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `getAllRatings`
3. [ReviewRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewRepository.java) `findAllRatings`
4. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `getStars` in `product-query-service`
