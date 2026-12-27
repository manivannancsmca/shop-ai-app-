# Ask to return a product

`POST /api/orders/{orderId}/returns`

The customer wants to send one product of a delivered order back. This is only a question: an admin must accept it
first. For two products, the customer asks two times.

| | |
|---|---|
| Who can call it | A customer, with the token of the browser. An AI application cannot do it |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useRequestReturn`), for the form in [Returns.jsx](../../../frontend/src/features/orders/Returns.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `orderId` | The id of the order, a number |
| Body | `productId` | Required. The product must be in the order |
| Body | `quantity` | Required, at least 1, and not more than the customer bought |
| Body | `reason` | Required, up to 500 characters |

```json
{ "productId": 16, "quantity": 1, "reason": "The bag was open." }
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
    B->>C: POST /api/orders/10007/returns
    C->>R: requestReturn(customer, order, product, quantity, reason)
    R->>D: Read the order with this id and this customer
    alt No such order
        R-->>B: 404 NOT_FOUND
    end
    R->>R: When was the order delivered?
    alt Not delivered yet
        R-->>B: 409 NOT_DELIVERED
    else More than 10 days ago
        R-->>B: 409 RETURN_TOO_LATE
    else The product is not in this order
        R-->>B: 404 NOT_FOUND
    end
    R->>D: Is there already a return for this product?
    alt Yes
        R-->>B: 409 ALREADY_RETURNED
    else More pieces than the customer bought
        R-->>B: 409 TOO_MANY_ITEMS
    end
    R->>R: Calculate the money: what the customer paid, with the coupon
    R->>D: Save the return (REQUESTED) and the event ReturnRequested, in one transaction
    R-->>C: Return
    C-->>B: 201 Created with the return
```

A product can be returned only once for each order, also if the shop refused the return. If the customer cancelled the
return, a new one is possible.

## Answer

`201 Created`. `refundAmount` is what the customer paid for these pieces, not the price of today.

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
  "status": "REQUESTED",
  "answer": null,
  "courier": null,
  "trackingNumber": null,
  "damagedQuantity": 0,
  "requestedAt": "2026-12-30T10:00:00Z",
  "updatedAt": "2026-12-30T10:00:00Z",
  "version": 0
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The order does not exist or belongs to somebody else, or the product is not in it |
| 409 | `NOT_DELIVERED` | The order is not delivered yet |
| 409 | `RETURN_TOO_LATE` | The delivery was more than 10 days ago |
| 409 | `ALREADY_RETURNED` | There is already a return for this product |
| 409 | `TOO_MANY_ITEMS` | The customer bought fewer pieces |
| 409 | `DATA_CONFLICT` | Two clicks at the same moment. The database accepts only the first one |

## After the answer

`notification-service` reads `ReturnRequested` and writes a message and an email to the customer. Then an admin decides:
[accept](post-admin-returns-id-accept.md) or [refuse](post-admin-returns-id-refuse.md). See [Events](../events.md).

## Read the code

1. [ReturnController](../../../services/order-service/src/main/java/com/shop/order/api/ReturnController.java) `request`
2. [ReturnService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnService.java) `requestReturn`
3. [OrderReturn](../../../services/order-service/src/main/java/com/shop/order/domain/OrderReturn.java): the constructor checks the quantity
4. [Order](../../../services/order-service/src/main/java/com/shop/order/domain/Order.java) `getPaidPrice`
5. [OrderEventService](../../../services/order-service/src/main/java/com/shop/order/application/OrderEventService.java) `saveReturnEvent`
