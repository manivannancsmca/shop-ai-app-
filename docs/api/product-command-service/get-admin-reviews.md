# List and search the reviews for the admin

`GET /api/admin/reviews`

One page of all reviews, also the hidden ones. The search looks in the text of the review and in the name and SKU of the
product. It uses its own tables with words, so it stays fast with very many reviews.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminReviewsPage.jsx](../../../frontend/src/features/admin/AdminReviewsPage.jsx), the admin chat ([ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx)) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `reviews`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?q=` | Up to 200 characters, default empty. Every word must be in the review, or in the name or SKU of the product. A part of a word is enough |
| Address | `?status=` | `VISIBLE` or `HIDDEN`. Without it: all |
| Address | `?from=`, `?to=` | Days like `2026-12-27`, both included. They count for the last change of the review. A day starts at midnight in India |
| Address | `?sort=` | Only `updatedAt`. Another word gives 400. Without it: the newest review first |
| Address | `?desc=` | Only together with `sort`: `true` = newest first, `false` (default) = oldest first |
| Address | `?page=` | 0 or more, default 0 |
| Address | `?size=` | 1 to 100, default 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminReviewController
    participant S as ReviewService
    participant F as WordIndex
    participant D as MySQL (product_command)
    B->>C: GET /api/admin/reviews?q=crisp
    C->>S: listReviews(text, status, options, page, size)
    S->>F: find(text, filters, page, size)
    opt There are search words
        F->>F: Which saved words contain "crisp"? (a list in memory)
    end
    F->>D: Read the ids of the reviews that fit, in the right order
    F-->>S: Ids of this page, and the total
    S->>D: Read these reviews with their products
    S-->>C: Reviews
    C-->>B: 200 with the reviews
```

`MySqlReviewFinder` is between `ReviewService` and `WordIndex`. It knows the names of the tables.
The product list helps with typing mistakes, but this list does not.

## Answer

`200 OK`:

```json
{
  "reviews": [
    {
      "id": 31,
      "productId": 16,
      "productName": "Potato Chips",
      "rating": 5,
      "text": "Very crispy.",
      "status": "VISIBLE",
      "updatedAt": "2026-12-27T12:30:00Z",
      "version": 0
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "hasMore": false
}
```

With search words, `total` is at most 1000. Then `hasMore` is `true` if there are more. The `text` is empty if the
customer deleted a hidden review.

No special errors.

## Read the code

1. [AdminReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/AdminReviewController.java) `list`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `listReviews`
3. [MySqlReviewFinder](../../../services/product-command-service/src/main/java/com/shop/productcommand/infrastructure/MySqlReviewFinder.java) `find`
4. [WordIndex](../../../services/product-command-service/src/main/java/com/shop/productcommand/infrastructure/WordIndex.java) `find`
5. [WordMemory](../../../services/product-command-service/src/main/java/com/shop/productcommand/infrastructure/WordMemory.java) `find`: the list of words in memory
