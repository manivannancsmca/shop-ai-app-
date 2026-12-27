# Show a hidden review again

`POST /api/admin/reviews/{id}/show`

Brings back a review that an admin hid. Everybody can read it again, and its stars count again.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [ReviewDetails.jsx](../../../frontend/src/features/admin/ReviewDetails.jsx) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `reviews`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the review |
| Body | `version` | Required. The version of the review that the admin read |

```json
{ "version": 1 }
```

The version is important here: the customer can change a hidden text. So an admin never shows a text that the admin did
not read.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminReviewController
    participant S as ReviewService
    participant D as MySQL (product_command)
    B->>C: POST /api/admin/reviews/31/show
    C->>S: show(id, version)
    S->>D: Read the review
    alt No such review
        S-->>B: 404 NOT_FOUND
    else The version is not the same
        S-->>B: 409 STALE_VERSION
    else The customer deleted the text
        S-->>B: 409 REVIEW_DELETED
    end
    S->>D: Save the status VISIBLE
    S-->>C: Review
    C-->>B: 200 with the review
```

## Answer

`200 OK` with the review and its new `version`:

```json
{
  "id": 31,
  "productId": 16,
  "productName": "Potato Chips",
  "rating": 3,
  "text": "Not bad.",
  "status": "VISIBLE",
  "updatedAt": "2026-12-27T12:30:00Z",
  "version": 2
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The review does not exist (any more) |
| 409 | `STALE_VERSION` | The customer or another admin just changed the review. Read it again |
| 409 | `REVIEW_DELETED` | The customer deleted the hidden review, so there is no text to show |

A review that is already visible gives no error. Then nothing changes.

## Read the code

1. [AdminReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/AdminReviewController.java) `show`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `show`, `findForChange`
3. [Review](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Review.java) `show`
