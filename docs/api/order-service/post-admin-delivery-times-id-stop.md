# Stop a delivery time

`POST /api/admin/delivery-times/{id}/stop`

From now on, customers cannot choose this time. We still bring the orders that already have it. There is no API
to delete a delivery time, only this one.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminDeliveryPage.jsx](../../../frontend/src/features/admin/AdminDeliveryPage.jsx), button "Stop" |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the delivery time, a number |
| Body | `version` | Required. The `version` from the [list](get-admin-delivery-times.md) that the admin sees |

```json
{ "version": 1 }
```

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminDeliveryController
    participant S as DeliveryService
    participant D as MySQL (orders)
    B->>C: POST /api/admin/delivery-times/3/stop
    C->>S: stop(id, version)
    S->>D: Read the delivery time
    alt No such delivery time
        S-->>B: 404 NOT_FOUND
    else Another version: somebody changed it
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save it with active = false
    S-->>C: Delivery time with the new version
    C-->>B: 200 with the delivery time
```

A customer who has an offer with this time, but no order yet, gets `409 DELIVERY_TIME_NOT_POSSIBLE` from
[POST /api/orders](post-orders.md).

## Answer

`200 OK` with the delivery time and its new `version`. If it is already stopped, there is no error, and the version
stays the same.

```json
{
  "id": 3,
  "city": "Chennai",
  "time": "10 am to 1 pm",
  "weekdays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
  "maxOrders": 30,
  "active": false,
  "version": 2
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no delivery time with this id |
| 409 | `STALE_VERSION` | Another admin changed it in the meantime. Load the list again |

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `stop`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `stop`, `findForChange`, `check`
3. [DeliveryWindow](../../../services/order-service/src/main/java/com/shop/order/domain/DeliveryWindow.java) `stop`
