# Show one order

`GET /api/orders/{id}`

Gives one order of the customer with its products and its progress. The website asks again every 2 seconds while the
order waits for another service, for example for the stock.

| | |
|---|---|
| Who can call it | A customer. An AI application can read it too, with a token that `commerce-mcp-server` exchanged |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useOrder`), and [HttpOrderClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpOrderClient.java) for the tool [get_my_orders](../commerce-mcp-server/post-mcp-get-my-orders.md) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`). `commerce-mcp-server` does not go through the gateway, so it has no limit here |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the order, a number. It is not the order number: `10007`, not `KD-10007` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as OrderController
    participant O as OrderService
    participant D as MySQL (orders)
    B->>C: GET /api/orders/10007
    C->>O: getOrder(customer, id)
    O->>D: Read the order with this id and this customer
    alt No such order
        O-->>B: 404 NOT_FOUND
    end
    O->>D: Read its products and its progress
    O-->>C: Order
    C-->>B: 200 with the order
```

The customer id comes from the token. So a customer who tries the id of another customer gets the same `404` as for
an order that does not exist.

## Answer

`200 OK`:

```json
{
  "id": 10007,
  "orderNumber": "KD-10007",
  "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
  "status": "SHIPPED",
  "items": [
    { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 2, "couponApplies": false }
  ],
  "address": { "fullName": "Test Customer", "mobile": "9000000000", "street": "1 Test Street", "city": "Chennai", "pinCode": "600001" },
  "deliveryTime": "Tuesday, 29 December, 10 am to 1 pm",
  "couponCode": null,
  "discount": 0.00,
  "total": 100.00,
  "currency": "INR",
  "placedAt": "2026-12-27T12:30:00Z",
  "courier": "Test Courier",
  "trackingNumber": "TC-1001",
  "progress": [
    { "status": "PLACED", "note": "We received your order.", "changedAt": "2026-12-27T12:30:00Z" },
    { "status": "STOCK_RESERVED", "note": "Your items are set aside for you.", "changedAt": "2026-12-27T12:30:02Z" },
    { "status": "CONFIRMED", "note": "Payment received. We are packing your order.", "changedAt": "2026-12-27T12:32:00Z" },
    { "status": "SHIPPED", "note": "Your order is on its way with Test Courier.", "changedAt": "2026-12-28T06:00:00Z" }
  ]
}
```

`deliveryTime` is `null` for the normal delivery with a courier. `courier` and `trackingNumber` are `null` until the
order is shipped. All statuses are in [OrderStatus](../../../services/order-service/src/main/java/com/shop/order/domain/OrderStatus.java).

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The order does not exist, or it belongs to somebody else |

## Read the code

1. [OrderController](../../../services/order-service/src/main/java/com/shop/order/api/OrderController.java) `get`
2. [OrderService](../../../services/order-service/src/main/java/com/shop/order/application/OrderService.java) `getOrder`, `findOrder`, `loadLists`
3. [OrderRepository](../../../services/order-service/src/main/java/com/shop/order/application/OrderRepository.java) `findByIdAndCustomerId`
4. [OrderResponse](../../../services/order-service/src/main/java/com/shop/order/api/OrderResponse.java) `from`
