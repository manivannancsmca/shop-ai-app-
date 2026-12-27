# List the days without delivery

`GET /api/admin/delivery-times/closed-days`

Gives the days on which our team brings nothing in any city, for example public holidays. Only today and later days are
in the list. Sundays are not in it, because we never deliver on Sundays.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminDeliveryPage.jsx](../../../frontend/src/features/admin/AdminDeliveryPage.jsx), tab "Days without delivery" |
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
    B->>C: GET /api/admin/delivery-times/closed-days
    C->>S: listBooked()
    S->>D: Count the orders from today on, for each day and delivery time
    C->>S: listClosedDays()
    S->>D: Read the closed days from today on
    C->>C: Add the number of orders to each closed day
    C-->>B: 200 with the list
```

## Answer

`200 OK`, the next day first. `orders` is the number of orders for this day in all cities. Customers chose the day
before the admin closed it, and these orders stay. The shop does not write to these customers, so the admin must do it.

```json
{
  "closedDays": [
    { "day": "2027-01-01", "orders": 2 },
    { "day": "2027-01-26", "orders": 0 }
  ]
}
```

No special errors.

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `listClosedDays`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `listBooked`, `listClosedDays`
3. [ClosedDayRepository](../../../services/order-service/src/main/java/com/shop/order/application/ClosedDayRepository.java) `findByClosedDayGreaterThanEqualOrderByClosedDay`
