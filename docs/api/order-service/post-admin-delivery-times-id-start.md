# Start a delivery time again

`POST /api/admin/delivery-times/{id}/start`

Customers can choose a stopped delivery time again. City, hours, weekdays and the number of orders are the same as
before.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminDeliveryPage.jsx](../../../frontend/src/features/admin/AdminDeliveryPage.jsx), button "Start again" |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the delivery time, a number |
| Body | `version` | Required. The `version` from the [list](get-admin-delivery-times.md) that the admin sees |

```json
{ "version": 2 }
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
    B->>C: POST /api/admin/delivery-times/3/start
    C->>S: start(id, version)
    S->>D: Read the delivery time
    alt No such delivery time
        S-->>B: 404 NOT_FOUND
    else Another version: somebody changed it
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save it with active = true
    S-->>C: Delivery time with the new version
    C-->>B: 200 with the delivery time
```

Orders that customers placed before the stop still count. So a day can be full from the first moment on.

## Answer

`200 OK` with the delivery time and its new `version`. If it is already active, there is no error, and the version
stays the same. Customers see the time at once in [GET /api/delivery-slots](get-delivery-slots.md).

```json
{
  "id": 3,
  "city": "Chennai",
  "time": "10 am to 1 pm",
  "weekdays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
  "maxOrders": 30,
  "active": true,
  "version": 3
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no delivery time with this id |
| 409 | `STALE_VERSION` | Another admin changed it in the meantime. Load the list again |

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `start`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `start`, `findForChange`
3. [DeliveryWindow](../../../services/order-service/src/main/java/com/shop/order/domain/DeliveryWindow.java) `start`
