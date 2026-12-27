# List the reviews of a product

`GET /api/reviews`

One page of the reviews that everybody can see, and the average number of stars. The answer never says who wrote a
review.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | `useReviews` in [reviewHooks.js](../../../frontend/src/features/reviews/reviewHooks.js), for [Reviews.jsx](../../../frontend/src/features/reviews/Reviews.jsx). `commerce-mcp-server` calls it directly for the tool [get_product_reviews](../commerce-mcp-server/post-mcp-get-product-reviews.md), in [HttpReviewClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpReviewClient.java) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `reviews`). None for `commerce-mcp-server`, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?productId=` | Required. The id of the product |
| Address | `?sort=` | `NEWEST_FIRST` (default), `BEST_FIRST` or `WORST_FIRST`. With the same stars, the newest review comes first |
| Address | `?page=` | 0 or more, default 0 |
| Address | `?size=` | 1 to 50, default 5 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser or commerce-mcp-server
    participant C as ReviewController
    participant S as ReviewService
    participant D as MySQL (product_command)
    B->>C: GET /api/reviews?productId=16
    C->>S: listVisibleReviews(product, sort, page, size)
    S->>D: Read one page of the VISIBLE reviews, and count all
    C->>S: getRatings(product)
    S->>D: Average and number of the VISIBLE reviews
    C-->>B: 200 with the reviews and the average
```

## Answer

`200 OK`:

```json
{
  "averageRating": 5.0,
  "reviews": [
    { "id": 31, "rating": 5, "text": "Very crispy.", "updatedAt": "2026-12-27T12:30:00Z" }
  ],
  "page": 0,
  "size": 5,
  "total": 1
}
```

The average has one digit after the point. It is `null` if there are no reviews.

No special errors. A product that does not exist gives an empty list and not 404.

## Read the code

1. [ReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ReviewController.java) `list`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `listVisibleReviews`, `getRatings`
3. [ReviewSort](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewSort.java)
