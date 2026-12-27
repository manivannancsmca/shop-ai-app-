# Create a delivery time

`POST /api/admin/delivery-times`

An admin adds a time in which our own team brings orders in one city, for example 10 am to 1 pm from Monday to Friday.
Later, the admin can change only the number of orders. For other hours, there must be a new delivery time.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [NewDeliveryTime.jsx](../../../frontend/src/features/admin/NewDeliveryTime.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `city` | Required, one of the names in [BigCity](../../../services/order-service/src/main/java/com/shop/order/domain/BigCity.java), for example `CHENNAI` |
| Body | `startHour` | Required, 6 to 21. Full hours in India: 10 means 10 am |
| Body | `endHour` | Required, 7 to 22, and later than `startHour` |
| Body | `weekdays` | Required, at least one, for example `MONDAY`. `SUNDAY` is not possible |
| Body | `maxOrders` | Required, 1 to 1000. How many orders we can bring on each day |

```json
{
  "city": "CHENNAI",
  "startHour": 10,
  "endHour": 13,
  "weekdays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
  "maxOrders": 20
}
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminDeliveryController
    participant S as DeliveryService
    participant D as MySQL (orders)
    B->>C: POST /api/admin/delivery-times
    C->>S: create(city, start, finish, weekdays, maxOrders)
    S->>S: Check the hours and the weekdays
    alt The finish is not later than the start
        S-->>B: 409 DELIVERY_HOURS_WRONG
    else Sunday is in the list
        S-->>B: 409 NO_DELIVERY_ON_SUNDAYS
    end
    S->>D: Read the delivery times of this city
    alt The same hours exist on one of these weekdays
        S-->>B: 409 DELIVERY_TIME_ALREADY_EXISTS
    end
    S->>D: Save the delivery time
    S-->>C: Delivery time
    C-->>B: 201 Created with the delivery time
```

Only exactly the same hours are an error. 10 am to 1 pm and 11 am to 2 pm are both possible in one city.

## Answer

`201 Created`. Customers see the new time at once in [GET /api/delivery-slots](get-delivery-slots.md).

```json
{
  "id": 3,
  "city": "Chennai",
  "time": "10 am to 1 pm",
  "weekdays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
  "maxOrders": 20,
  "active": true,
  "version": 0
}
```

| Status | Code | When |
|---|---|---|
| 409 | `DELIVERY_HOURS_WRONG` | `endHour` is not later than `startHour` |
| 409 | `NO_DELIVERY_ON_SUNDAYS` | `weekdays` has `SUNDAY` |
| 409 | `DELIVERY_TIME_ALREADY_EXISTS` | This city has the same hours on one of these weekdays. A stopped time counts too: start it again |

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `create`
2. [CreateDeliveryWindowRequest](../../../services/order-service/src/main/java/com/shop/order/api/CreateDeliveryWindowRequest.java): the rules for the fields
3. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `create`
4. [DeliveryWindow](../../../services/order-service/src/main/java/com/shop/order/domain/DeliveryWindow.java) `isSameTimeAs`, and the constructor with the other rules
