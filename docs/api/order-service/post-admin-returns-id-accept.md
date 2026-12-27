# Accept a return

`POST /api/admin/returns/{id}/accept`

The admin says yes, so the customer can send the product. No money goes back yet. That happens when the product
[arrives](post-admin-returns-id-receive.md).

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminReturnsPage.jsx](../../../frontend/src/features/admin/AdminReturnsPage.jsx) (`ReturnActions`) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the return, for example 12 for `R-12` |
| Body | `version` | Required, the version from the [list](get-admin-returns.md). So nobody decides about an old state |

```json
{ "version": 0 }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminReturnController
    participant S as ReturnService
    participant D as MySQL (order_returns)
    B->>C: POST /api/admin/returns/12/accept
    C->>S: accept(id, version)
    S->>D: Read the return
    alt No such return
        S-->>B: 404 NOT_FOUND
    else It has another version now
        S-->>B: 409 STALE_VERSION
    else The status is not REQUESTED
        S-->>B: 409 WRONG_RETURN_STATUS
    end
    S->>D: Save the status ACCEPTED and the event ReturnAccepted, in one transaction
    S-->>C: Return
    C-->>B: 200 with the return
```

If two changes come at exactly the same moment, the database takes only the first one. The other one gets
`STALE_VERSION` too.

## Answer

`200 OK` with the changed return and its new `version`:

```json
{
  "id": 12,
  "returnNumber": "R-12",
  "orderId": 10007,
  "productId": 16,
  "productName": "Potato Chips",
  "quantity": 2,
  "refundAmount": 100.00,
  "currency": "INR",
  "reason": "The bags are open.",
  "status": "ACCEPTED",
  "answer": null,
  "courier": null,
  "trackingNumber": null,
  "damagedQuantity": 0,
  "requestedAt": "2026-12-28T15:00:00Z",
  "updatedAt": "2026-12-29T08:00:00Z",
  "version": 1
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no return with this id. Maybe the customer cancelled it, then it is deleted |
| 409 | `STALE_VERSION` | Somebody changed the return since the admin read it. Load the list again |
| 409 | `WRONG_RETURN_STATUS` | The return is not new, for example it is already accepted or refused |

## After the answer

`notification-service` reads `ReturnAccepted` and tells the customer how to send the parcel, with the return number for
the box. No other service does something. See [Events](../events.md).

## Read the code

1. [AdminReturnController](../../../services/order-service/src/main/java/com/shop/order/api/AdminReturnController.java) `accept`
2. [ReturnService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnService.java) `accept`, `findForChange`, `saveWithEvent`
3. [OrderReturn](../../../services/order-service/src/main/java/com/shop/order/domain/OrderReturn.java) `accept`
4. [OrderEventService](../../../services/order-service/src/main/java/com/shop/order/application/OrderEventService.java) `saveReturnEvent`
