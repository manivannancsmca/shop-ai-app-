# Get the stars for some products

`GET /api/reviews/ratings`

Gives the average and the number of reviews for up to 100 products in one call. The product cards need it.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | `useRatings` in [reviewHooks.js](../../../frontend/src/features/reviews/reviewHooks.js), for [ProductGrid.jsx](../../../frontend/src/features/catalogue/ProductGrid.jsx) and [ProductPage.jsx](../../../frontend/src/features/catalogue/ProductPage.jsx). `commerce-mcp-server` calls it directly for its product tools, in [HttpReviewClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpReviewClient.java) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `reviews`). None for `commerce-mcp-server`, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?productIds=` | Required, 1 to 100 ids, for example `16,21` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser or commerce-mcp-server
    participant C as ReviewController
    participant S as ReviewService
    participant D as MySQL (product_command)
    B->>C: GET /api/reviews/ratings?productIds=16,21
    C->>S: getRatings(ids)
    S->>D: Average and number of the VISIBLE reviews for each product
    S-->>C: Ratings
    C-->>B: 200 with the ratings
```

The stars are only a small help. If this call fails, the website and `commerce-mcp-server` show the products without
stars.

## Answer

`200 OK`. Product 21 is missing here, because it has no reviews that everybody can see.

```json
[
  { "productId": 16, "averageRating": 4.3, "reviewCount": 3 }
]
```

No special errors.

## Read the code

1. [ReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ReviewController.java) `getRatings`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `getRatings`
3. [ReviewRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewRepository.java) `findRatings`
4. [RatingSummary](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/RatingSummary.java): rounds the average to one digit
