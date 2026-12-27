# Show my last returns from all orders

`GET /api/orders/returns`

Gives the last 10 returns of the customer. Our AI "Ask Kadai" needs it for "Where is my return?". For the returns of one
order, there is [another API](get-orders-orderid-returns.md).

| | |
|---|---|
| Who can call it | A customer. The token of an AI application is allowed too |
| Called from | [HttpOrderClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpOrderClient.java) for the tool [get_my_returns](../commerce-mcp-server/post-mcp-get-my-returns.md). The website does not call it |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`). `commerce-mcp-server` does not go through the gateway, so it has no limit |

## Request

Nothing. The customer always comes from the token.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant A as commerce-mcp-server
    participant C as CustomerReturnController
    participant R as ReturnService
    participant D as MySQL (order_returns)
    A->>C: GET /api/orders/returns
    C->>R: listLastReturns(customer)
    R->>D: Read the last 10 returns
    R-->>C: Returns, the newest first
    C-->>A: 200 with the list
```

## Answer

`200 OK` with a list, the newest return first. It is empty if the customer has no returns.

```json
[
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
```

The fields are the same as in [the returns of one order](get-orders-orderid-returns.md).

No special errors.

## Read the code

1. [CustomerReturnController](../../../services/order-service/src/main/java/com/shop/order/api/CustomerReturnController.java) `listLastReturns`
2. [ReturnService](../../../services/order-service/src/main/java/com/shop/order/application/ReturnService.java) `listLastReturns`
3. [OrderReturnRepository](../../../services/order-service/src/main/java/com/shop/order/application/OrderReturnRepository.java) `findTop10ByCustomerIdOrderByIdDesc`
