# Close a day for deliveries

`PUT /api/admin/delivery-times/closed-days/{day}`

On this day, our team brings nothing in any city, for example on a public holiday. Customers cannot choose the day any
more. Orders that customers already placed for this day stay, and nobody gets an email.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminDeliveryPage.jsx](../../../frontend/src/features/admin/AdminDeliveryPage.jsx), button "Add this day" |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `day` | A date, for example `2027-01-01`. There is no other check: a Sunday or an old day is accepted too |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminDeliveryController
    participant S as DeliveryService
    participant D as MySQL (orders)
    B->>C: PUT /api/admin/delivery-times/closed-days/2027-01-01
    C->>S: closeDay(day)
    S->>D: Is this day already closed?
    opt Not yet
        S->>D: Save the day
    end
    C-->>B: 204 No Content
```

It is a `PUT`, because a second click changes nothing. A customer who has an offer for this day, but no order yet, gets
`409 DELIVERY_TIME_NOT_POSSIBLE` from [POST /api/orders](post-orders.md).

## Answer

`204 No Content`, without a body. The [list](get-admin-delivery-times-closed-days.md) shows how many orders are already
there for this day.

| Status | Code | When |
|---|---|---|
| 409 | `DATA_CONFLICT` | Two admins closed the same day at the same moment. The day is closed then |

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `closeDay`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `closeDay`, `findOpenDays`
3. [ClosedDay](../../../services/order-service/src/main/java/com/shop/order/domain/ClosedDay.java): the day is the id, so each day is there only once
