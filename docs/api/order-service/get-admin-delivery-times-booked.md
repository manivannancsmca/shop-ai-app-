# Show how many orders we have to bring

`GET /api/admin/delivery-times/booked`

Gives the number of orders for each delivery time and each day, from today on. Only times with at least one order are in
the list. Stopped delivery times are there too, because we still bring their orders.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminDeliveryPage.jsx](../../../frontend/src/features/admin/AdminDeliveryPage.jsx), tab "Orders to bring", and [ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx) (Ask Kadai for admins) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminDeliveryController
    participant S as DeliveryService
    participant D as MySQL (orders)
    B->>C: GET /api/admin/delivery-times/booked
    C->>S: listWindows()
    S->>D: Read all delivery times
    C->>S: listBooked()
    S->>D: Count the orders from today on, for each day and delivery time
    C->>C: Add the city, the hours and the highest number
    C-->>B: 200 with the list
```

Orders with the status `CANCELLED`, `REFUND_PENDING` or `REFUNDED` do not count. All other orders count, also orders of
today that already arrived.

## Answer

`200 OK`, sorted by day. The list can be empty.

```json
{
  "booked": [
    { "windowId": 3, "day": "2026-12-29", "city": "Chennai", "time": "10 am to 1 pm", "orders": 12, "maxOrders": 20 }
  ]
}
```

`orders` can be higher than `maxOrders`, if an admin made the number lower later. The orders themselves come from
[GET /api/admin/orders/deliveries](get-admin-orders-deliveries.md).

No special errors.

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `listBooked`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `listWindows`, `listBooked`
3. [OrderRepository](../../../services/order-service/src/main/java/com/shop/order/application/OrderRepository.java) `countDeliveriesFrom`
