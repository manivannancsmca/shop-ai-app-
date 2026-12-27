# List the delivery times

`GET /api/admin/delivery-times`

Gives all times in which our own team brings orders in the big cities, also the stopped ones. The list has no pages,
because there are only a few cities and times.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminDeliveryPage.jsx](../../../frontend/src/features/admin/AdminDeliveryPage.jsx), tab "Times" |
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
    B->>C: GET /api/admin/delivery-times
    C->>S: listWindows()
    S->>D: Read all delivery times, sorted by city, start and finish
    S-->>C: Delivery times
    C-->>B: 200 with the list
```

In the code, a delivery time is called a *window* (`DeliveryWindow`).

## Answer

`200 OK`. `maxOrders` is for each day, not for the whole week. `version` is needed for every change.

```json
{
  "windows": [
    {
      "id": 3,
      "city": "Chennai",
      "time": "10 am to 1 pm",
      "weekdays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
      "maxOrders": 20,
      "active": true,
      "version": 0
    }
  ]
}
```

No special errors.

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `list`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `listWindows`
3. [DeliveryWindowResponse](../../../services/order-service/src/main/java/com/shop/order/api/DeliveryWindowResponse.java) `from`
