# Write or change my review

`PUT /api/reviews/mine`

Saves the review of the customer for one product. Each customer has at most one review for a product, so a second call
changes the first review. Only a customer who received the product can write one.

| | |
|---|---|
| Who can call it | A customer. An admin gets 403 |
| Called from | `useSaveReview` in [reviewHooks.js](../../../frontend/src/features/reviews/reviewHooks.js), for [ReviewForm.jsx](../../../frontend/src/features/reviews/ReviewForm.jsx) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `reviews`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `productId` | Required. The id of the product |
| Body | `rating` | Required, 1 to 5 stars |
| Body | `text` | Required, up to 2000 characters. Spaces at the beginning and at the end are removed |

```json
{ "productId": 16, "rating": 5, "text": "Very crispy." }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ReviewController
    participant S as ReviewService
    participant D as MySQL (product_command)
    B->>C: PUT /api/reviews/mine
    C->>S: saveReview(customer, product, rating, text)
    S->>D: Did this customer receive the product?
    alt No
        S-->>B: 409 NOT_RECEIVED
    end
    S->>D: Read the review of this customer
    alt There is one
        S->>D: Change the stars and the text. The status stays
    else No review yet
        S->>D: Read the product
        S->>D: Save a new review (VISIBLE)
    end
    S->>D: Save the words of the text for the search of the admin
    Note over S,D: All of this is one transaction
    S-->>C: Review
    C-->>B: 200 with the review
```

A hidden review stays hidden after a change. Otherwise a customer could bring it back with a small change.

## Answer

`200 OK`, also for a new review:

```json
{ "canReview": true, "rating": 5, "text": "Very crispy.", "status": "VISIBLE" }
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist here |
| 409 | `NOT_RECEIVED` | The customer did not receive this product |
| 409 | `DATA_CONFLICT` | Two calls saved the first review at the same moment |
| 409 | `STALE_VERSION` | An admin hid or showed the review at the same moment |

There is no event. The stars on the website come from this table, so they are new at once.

## Read the code

1. [ReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ReviewController.java) `saveOwn`
2. [SaveReviewRequest](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/SaveReviewRequest.java) with the rules for the fields
3. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `saveReview`, `canReview`
4. [Review](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Review.java) `change`
5. [MySqlReviewFinder](../../../services/product-command-service/src/main/java/com/shop/productcommand/infrastructure/MySqlReviewFinder.java) `updateReview`, `updateProduct`
