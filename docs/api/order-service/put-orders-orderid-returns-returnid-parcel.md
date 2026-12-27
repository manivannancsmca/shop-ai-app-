# Save the tracking number of a returned parcel

`PUT /api/orders/{orderId}/returns/{returnId}/parcel`

The customer gave the parcel to a courier and writes the tracking number. The customer can send it again to correct a
wrong number. The status stays `ACCEPTED`, because an admin still has to say when the parcel arrives.

| | |
|---|---|
| Who can call it | A customer, with the token of the browser. An AI application cannot do it |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useSendReturn`), for [ReturnParcel.jsx](../../../frontend/src/features/orders/ReturnParcel.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `orderId` | The id of the order, a number |
| Address | `returnId` | The id of the return, a number: `12`, not `R-12` |
| Body | `courier` | Required, up to 50 characters |
| Body | `trackingNumber` | Required, up to 50 characters |

```json
{ "courier": "Test Courier", "trackingNumber": "TC-2002" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ReturnController
    participant R as ReturnService
    participant D as MySQL (orders)
    B->>C: PUT /api/orders/10007/returns/12/parcel
    C->>R: markSent(customer, order, return, courier, number)
    R->>D: Read the return of this customer and this order
    alt No such return
        R-->>B: 404 NOT_FOUND
    else The status is not ACCEPTED
        R-->>B: 409 WRONG_RETURN_STATUS
    end
    R->>D: Save the courier, the number and the event ReturnSent, in one transaction
    alt The return was changed at the same moment
        R-->>B: 409 STALE_VERSION
    end
    R-->>C: Return
    C-->>B: 200 with the return
```

The number is not a must. An admin can receive a parcel without it. But with a number, the customer cannot
[cancel the return](delete-orders-orderid-returns-returnid.md) any more.

## Answer

`200 OK` with the return:

```json
{
  "id": 12,
  "returnNumber": "R-12",
  "orderId": 10007,
  "productId": 16,
  "productName": "Potato Chips",
  "quantity": 1,
  "refundAmount": 50.00,
  "currency": "INR",
  "reason": "The bag was open.",
  "status": "ACCEPTED",
  "answer": null,
  "courier": "Test Courier",
  "trackingNumber": "TC-2002",
  "damagedQuantity": 0,
  "requestedAt": "2026-12-30T10:00:00Z",
  "updatedAt": "2026-12-31T08:00:00Z",
  "version": 2
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no such return in this order of this customer |
| 409 | `WRONG_RETURN_STATUS` | The return is not accepted yet, is refused, or the parcel already arrived |
| 409 | `STALE_VERSION` | An admin changed the return at the same moment |

## After the answer

The event `ReturnSent` goes to Kafka, but no other service does something with it, and there is no email. The admin sees
it in the history of the order, see [GET /api/admin/orders/{id}/saga](get-admin-orders-id-saga.md).
[Events](../events.md) shows how an event travels.

## Read the code

1. [ReturnController](../../../services/order-service/src/main/java/com/shop/order/api/ReturnController.java) `markSent`
2. [ReturnService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnService.java) `markSent`, `saveWithEvent`
3. [OrderReturn](../../../services/order-service/src/main/java/com/shop/order/domain/OrderReturn.java) `markSent`
4. [OrderEventService](../../../services/order-service/src/main/java/com/shop/order/application/OrderEventService.java) `saveReturnEvent`
