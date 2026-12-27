# Delete my review

`DELETE /api/reviews/mine`

Deletes the review of the customer for one product. The address has no review id, so nobody can delete the review of
another person. After this, the customer can write a new one.

| | |
|---|---|
| Who can call it | A customer. An admin gets 403 |
| Called from | `useDeleteReview` in [reviewHooks.js](../../../frontend/src/features/reviews/reviewHooks.js), for [ReviewForm.jsx](../../../frontend/src/features/reviews/ReviewForm.jsx) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `reviews`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?productId=` | Required. The id of the product |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ReviewController
    participant S as ReviewService
    participant D as MySQL (product_command)
    B->>C: DELETE /api/reviews/mine?productId=16
    C->>S: deleteOwnReview(customer, product)
    S->>D: Read the review of this customer
    alt No review, or its text is already deleted
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Remove its words from the search of the admin
    alt The review is VISIBLE
        S->>D: Delete the row
    else An admin hid it (HIDDEN)
        S->>D: Delete only the text and keep the row
    end
    C-->>B: 204 No Content
```

Why keep the row of a hidden review? Without it, the customer could send the same text again, and everybody would see it.
With the row, a new review is hidden too.

## Answer

`204 No Content`, without a body.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The customer has no review for this product. A second click gives this too |
| 409 | `STALE_VERSION` | An admin hid or showed the review at the same moment |

## Read the code

1. [ReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ReviewController.java) `deleteOwn`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `deleteOwnReview`
3. [Review](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Review.java) `deleteText`, `hasText`
