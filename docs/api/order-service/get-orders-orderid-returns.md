# Show the returns of my order

`GET /api/orders/{orderId}/returns`

Gives all returns of one order, and until when the customer can ask for a new one. The order itself stays `DELIVERED`,
because the customer may keep the other products.

| | |
|---|---|
| Who can call it | A customer. The token of an AI application is allowed too, but no tool uses it |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useReturns`), for [Returns.jsx](../../../frontend/src/features/orders/Returns.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `orderId` | The id of the order, a number |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ReturnController
    participant R as ReturnService
    participant D as MySQL (orders)
    B->>C: GET /api/orders/10007/returns
    C->>R: listReturns(customer, order)
    R->>D: Read the order with this id and this customer
    alt No such order
        R-->>B: 404 NOT_FOUND
    end
    R->>D: Read the returns of this order, the oldest first
    C->>R: getLastMomentToReturn(customer, order)
    R->>D: Read the order and its progress. When was it delivered?
    C-->>B: 200 with the returns and the last moment
```

## Answer

`200 OK`. `returnUntil` is 10 days after the delivery. It can be in the past, and it is `null` if the order is not
delivered yet. `returns` can be empty.

```json
{
  "returnUntil": "2027-01-08T09:00:00Z",
  "returns": [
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
      "courier": null,
      "trackingNumber": null,
      "damagedQuantity": 0,
      "requestedAt": "2026-12-30T10:00:00Z",
      "updatedAt": "2026-12-30T12:00:00Z",
      "version": 1
    }
  ]
}
```

| Field | What it means |
|---|---|
| `status` | `REQUESTED`, `ACCEPTED`, `REFUND_PENDING`, `REFUNDED` or `REFUSED`, see [ReturnStatus](../../../services/order-service/src/main/java/com/shop/order/domain/ReturnStatus.java) |
| `answer` | Why the shop refused the return. In all other cases it is `null` |
| `courier`, `trackingNumber` | `null` until the customer writes them |
| `damagedQuantity` | Pieces that arrived, but the shop cannot sell them again |

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The order does not exist, or it belongs to somebody else |

## Read the code

1. [ReturnController](../../../services/order-service/src/main/java/com/shop/order/api/ReturnController.java) `list`
2. [ReturnService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnService.java) `listReturns`, `getLastMomentToReturn`
3. [Order](../../../services/order-service/src/main/java/com/shop/order/domain/Order.java) `getDeliveredAt`
4. [ReturnResponse](../../../services/order-service/src/main/java/com/shop/order/api/ReturnResponse.java) `from`
