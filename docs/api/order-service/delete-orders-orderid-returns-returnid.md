# Cancel my return

`DELETE /api/orders/{orderId}/returns/{returnId}`

The customer wants to keep the product. We delete the return, so the customer can ask again later. This works until the
customer writes a tracking number.

| | |
|---|---|
| Who can call it | A customer, with the token of the browser. An AI application cannot do it |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useCancelReturn`), for [Returns.jsx](../../../frontend/src/features/orders/Returns.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `orderId` | The id of the order, a number |
| Address | `returnId` | The id of the return, a number: `12`, not `R-12` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ReturnController
    participant R as ReturnService
    participant D as MySQL (orders)
    B->>C: DELETE /api/orders/10007/returns/12
    C->>R: cancelReturn(customer, order, return)
    R->>D: Read the return of this customer and this order
    alt No such return
        R-->>B: 404 NOT_FOUND
    else The status is not REQUESTED or ACCEPTED
        R-->>B: 409 WRONG_RETURN_STATUS
    else There is a tracking number
        R-->>B: 409 PARCEL_ALREADY_SENT
    end
    R->>D: Save the event ReturnCancelled and delete the return, in one transaction
    alt The return was changed at the same moment
        R-->>B: 409 STALE_VERSION
    end
    C-->>B: 204 No Content
```

The return is gone, but the history of the order still shows it, because every event is saved there too.

## Answer

`204 No Content`, without a body.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no such return in this order of this customer. Also after a second click |
| 409 | `WRONG_RETURN_STATUS` | The shop refused the return, or the parcel already arrived |
| 409 | `PARCEL_ALREADY_SENT` | The customer already wrote a tracking number |
| 409 | `STALE_VERSION` | The return was changed at the same moment, for example an admin accepted it |

## After the answer

`notification-service` reads `ReturnCancelled` and tells the customer to keep the product, with a message and an email.
See [Events](../events.md).

## Read the code

1. [ReturnController](../../../services/order-service/src/main/java/com/shop/order/api/ReturnController.java) `cancel`
2. [ReturnService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnService.java) `cancelReturn`
3. [OrderReturn](../../../services/order-service/src/main/java/com/shop/order/domain/OrderReturn.java) `checkCanBeCancelled`
4. [OrderEventService](../../../services/order-service/src/main/java/com/shop/order/application/OrderEventService.java) `saveReturnEvent`
