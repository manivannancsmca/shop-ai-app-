# Mark a returned product as arrived

`POST /api/admin/returns/{id}/receive`

The parcel of the customer is here. The admin writes how many pieces are damaged, and then the refund starts.
The customer gets the full amount, also for damaged pieces. But only the good pieces go back into the stock.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [ReceiveReturn.jsx](../../../frontend/src/features/admin/ReceiveReturn.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the return, for example 12 for `R-12` |
| Body | `version` | Required, the version from the [list](get-admin-returns.md). So nobody decides about an old state |
| Body | `damagedQuantity` | Required, 0 or more, and not more than the pieces of the return |

```json
{ "version": 2, "damagedQuantity": 1 }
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
    B->>C: POST /api/admin/returns/12/receive
    C->>S: receive(id, version, damagedQuantity)
    S->>D: Read the return
    alt No such return
        S-->>B: 404 NOT_FOUND
    else It has another version now
        S-->>B: 409 STALE_VERSION
    else The status is not ACCEPTED
        S-->>B: 409 WRONG_RETURN_STATUS
    else More damaged pieces than the customer returned
        S-->>B: 409 TOO_MANY_ITEMS
    end
    S->>D: Save REFUND_PENDING, the damaged pieces and the event ReturnReceived, in one transaction
    S-->>C: Return
    C-->>B: 200 with the return
```

If two changes come at exactly the same moment, the database takes only the first one. The other one gets
`STALE_VERSION` too.

The admin can do this also if the customer never wrote a tracking number.

## Answer

`200 OK` with the changed return. The status is `REFUND_PENDING`, because the money is not sent yet:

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
  "status": "REFUND_PENDING",
  "answer": null,
  "courier": "Blue Dart",
  "trackingNumber": "BD-2002",
  "damagedQuantity": 1,
  "requestedAt": "2026-12-28T15:00:00Z",
  "updatedAt": "2026-12-31T10:00:00Z",
  "version": 3
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no return with this id. Maybe the customer cancelled it, then it is deleted |
| 409 | `STALE_VERSION` | Somebody changed the return since the admin read it. Load the list again |
| 409 | `WRONG_RETURN_STATUS` | The return is not accepted yet, or it is already finished |
| 409 | `TOO_MANY_ITEMS` | `damagedQuantity` is more than the pieces of the return |

## After the answer

```mermaid
sequenceDiagram
    autonumber
    participant O as order-service
    participant K as Kafka
    participant I as inventory-service
    participant P as payment-service
    participant N as notification-service
    O->>K: ReturnReceived
    par
        K->>I: Add the good pieces to the stock
    and
        K->>P: Save a refund for this return
        P->>P: A job sends the money back, every 10 seconds until it works
        P->>K: RefundCompleted
        K->>O: The return is now REFUNDED
        K->>N: Message and email to the customer
    end
```

The order itself stays `DELIVERED`. See [Events](../events.md) for all events.

## Read the code

1. [AdminReturnController](../../../services/order-service/src/main/java/com/shop/order/api/AdminReturnController.java) `receive`
2. [ReturnService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnService.java) `receive`, `findForChange`, `saveWithEvent`
3. [OrderReturn](../../../services/order-service/src/main/java/com/shop/order/domain/OrderReturn.java) `receive`, `markRefunded`
4. [ReservationService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/ReservationService.java) `takeBackStock` in `inventory-service`
5. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `returnReceived` in `payment-service`
6. [PaymentJob](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/PaymentJob.java) `sendReturnRefunds` in `payment-service`
7. [OrderSagaService](../../../services/order-service/src/main/java/com/shop/order/application/OrderSagaService.java) `refundCompleted`
