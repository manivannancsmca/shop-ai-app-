# Hide a review

`POST /api/admin/reviews/{id}/hide`

Takes a review out of the shop, for example because of bad words. Its stars do not count any more. An admin can never
change the text or the stars. To undo it, use [POST /api/admin/reviews/{id}/show](post-admin-reviews-id-show.md).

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
{ "version": 0 }
```

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminReviewController
    participant S as ReviewService
    participant D as MySQL (product_command)
    B->>C: POST /api/admin/reviews/31/hide
    C->>S: hide(id, version)
    S->>D: Read the review
    alt No such review
        S-->>B: 404 NOT_FOUND
    else The version is not the same
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save the status HIDDEN
    S-->>C: Review
    C-->>B: 200 with the review
```

The customer still sees their own review, with the status `HIDDEN`. A changed text stays hidden too.
Nobody gets a message or an event.

## Answer

`200 OK` with the review and its new `version`:

```json
{
  "id": 31,
  "productId": 16,
  "productName": "Potato Chips",
  "rating": 1,
  "text": "Some bad words.",
  "status": "HIDDEN",
  "updatedAt": "2026-12-27T12:30:00Z",
  "version": 1
}
```

`updatedAt` does not change. It is the time of the last change by the customer.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The review does not exist (any more) |
| 409 | `STALE_VERSION` | The customer or another admin just changed the review. Read it again |

A review that is already hidden gives no error. Then nothing changes.

## Read the code

1. [AdminReviewController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/AdminReviewController.java) `hide`
2. [ReviewService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewService.java) `hide`, `findForChange`
3. [Review](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Review.java) `hide`
