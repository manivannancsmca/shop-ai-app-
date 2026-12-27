# List my orders

`GET /api/orders`

Gives one page of the orders of the customer. The newest order comes first.
The checkout uses it too, to fill the form with the address of the last order.

| | |
|---|---|
| Who can call it | A customer. An AI application can read it too, with a token that `commerce-mcp-server` exchanged |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useOrders`), and [HttpOrderClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpOrderClient.java) for the tool [get_my_orders](../commerce-mcp-server/post-mcp-get-my-orders.md) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`). `commerce-mcp-server` does not go through the gateway, so it has no limit here |

## Request

| Where | Name | Rule |
|---|---|---|
| Query | `page` | The first page is 0. Default 0 |
| Query | `size` | 1 to 100. Default 20. The website sends 10, `commerce-mcp-server` sends 5 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as OrderController
    participant O as OrderService
    participant D as MySQL (orders)
    B->>C: GET /api/orders?page=0&size=10
    C->>O: listOrders(customer, page, size)
    O->>D: Read one page of the orders of this customer, newest first
    O->>D: Read the products and the progress of these orders
    O-->>C: Page of orders
    C-->>B: 200 with the list
```

The customer id comes from the token, so nobody can ask for the orders of somebody else.

## Answer

`200 OK`. A customer without orders gets an empty list. `total` is the number of all orders, not only of this page.

```json
{
  "orders": [
    {
      "id": 10007,
      "orderNumber": "KD-10007",
      "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "status": "PLACED",
      "items": [
        { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 2, "couponApplies": false }
      ],
      "address": { "fullName": "Test Customer", "mobile": "9000000000", "street": "1 Test Street", "city": "Chennai", "pinCode": "600001" },
      "deliveryTime": null,
      "couponCode": null,
      "discount": 0.00,
      "total": 100.00,
      "currency": "INR",
      "placedAt": "2026-12-27T12:30:00Z",
      "courier": null,
      "trackingNumber": null,
      "progress": [
        { "status": "PLACED", "note": "We received your order.", "changedAt": "2026-12-27T12:30:00Z" }
      ]
    }
  ],
  "page": 0,
  "size": 10,
  "total": 1
}
```

Each order has the same fields as in [GET /api/orders/{id}](get-orders-id.md).

No special errors.

## Read the code

1. [OrderController](../../../services/order-service/src/main/java/com/shop/order/api/OrderController.java) `list`
2. [OrderService](../../../services/order-service/src/main/java/com/shop/order/application/OrderService.java) `listOrders`, `loadLists`
3. [OrderRepository](../../../services/order-service/src/main/java/com/shop/order/application/OrderRepository.java) `findByCustomerId`
