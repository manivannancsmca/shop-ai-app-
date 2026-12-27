# Change the number of orders of a delivery time

`PUT /api/admin/delivery-times/{id}`

An admin changes how many orders our team can bring at this time on each day. Besides stop and start, this is the only
possible change. Orders that customers already placed stay, also if there are more of them than the new number.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [ChangeMaxOrders.jsx](../../../frontend/src/features/admin/ChangeMaxOrders.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the delivery time, a number |
| Body | `maxOrders` | Required, 1 to 1000 |
| Body | `version` | Required. The `version` from the [list](get-admin-delivery-times.md) that the admin sees |

```json
{ "maxOrders": 30, "version": 0 }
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
    B->>C: PUT /api/admin/delivery-times/3
    C->>S: changeMaxOrders(id, version, maxOrders)
    S->>D: Read the delivery time
    alt No such delivery time
        S-->>B: 404 NOT_FOUND
    else Another version: somebody changed it
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save the new number
    S-->>C: Delivery time with the new version
    C-->>B: 200 with the delivery time
```

With a lower number, a day can be full at once. Then new customers cannot choose this time on this day.

## Answer

`200 OK` with the delivery time and its new `version`:

```json
{
  "id": 3,
  "city": "Chennai",
  "time": "10 am to 1 pm",
  "weekdays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
  "maxOrders": 30,
  "active": true,
  "version": 1
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no delivery time with this id |
| 409 | `STALE_VERSION` | Another admin changed it in the meantime. Load the list again |

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `changeMaxOrders`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `changeMaxOrders`, `findForChange`
3. [DeliveryWindow](../../../services/order-service/src/main/java/com/shop/order/domain/DeliveryWindow.java) `changeMaxOrders`
