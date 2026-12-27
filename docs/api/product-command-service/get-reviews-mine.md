# Show my own review of a product

`GET /api/reviews/mine`

Tells the customer two things: may I write a review for this product, and what did I write until now?
The customer id comes from the token, so nobody can ask for another person.

| | |
|---|---|
| Who can call it | A customer. An admin gets 403 |
| Called from | `useOwnReview` in [reviewHooks.js](../../../frontend/src/features/reviews/reviewHooks.js), for [ReviewForm.jsx](../../../frontend/src/features/reviews/ReviewForm.jsx) |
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
    B->>C: GET /api/reviews/mine?productId=16
    C->>S: findOwnReview(customer, product)
    S->>D: Read the review of this customer
    opt There is no review
        C->>S: canReview(customer, product)
        S->>D: Did this customer receive the product?
    end
    C-->>B: 200 with the review, or only with canReview
```

This service knows who received what from the event `OrderDelivered`, see [Events](../events.md).

## Answer

`200 OK`:

```json
{ "canReview": true, "rating": 5, "text": "Very crispy.", "status": "VISIBLE" }
```

| Situation | `canReview` | `rating`, `text` | `status` |
|---|---|---|---|
| The customer did not receive the product | `false` | `null` | `null` |
| Received, but no review yet | `true` | `null` | `null` |
| There is a review | `true` | The review | `VISIBLE`, or `HIDDEN` if an admin hid it |
| The customer deleted a hidden review | `true` | `null` | `HIDDEN`. A new review is hidden too |

No special errors. A product that does not exist gives `canReview: false` and not 404.

## Read the code

1. [ReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ReviewController.java) `getOwn`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `findOwnReview`, `canReview`, `orderDelivered`
3. [OwnReviewResponse](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/OwnReviewResponse.java) `from`, `withoutReview`
