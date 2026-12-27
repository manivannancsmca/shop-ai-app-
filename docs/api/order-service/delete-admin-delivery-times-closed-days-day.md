# Deliver again on a closed day

`DELETE /api/admin/delivery-times/closed-days/{day}`

The admin takes a day out of the list of days without delivery. Customers can choose it again, if it is one of the next
7 days and not a Sunday.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminDeliveryPage.jsx](../../../frontend/src/features/admin/AdminDeliveryPage.jsx), button "Deliver again" |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `day` | A date, for example `2027-01-01` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminDeliveryController
    participant S as DeliveryService
    participant D as MySQL (orders)
    B->>C: DELETE /api/admin/delivery-times/closed-days/2027-01-01
    C->>S: openDay(day)
    S->>D: Read the closed day
    opt It is there
        S->>D: Delete it
    end
    C-->>B: 204 No Content
```

## Answer

`204 No Content`, without a body. The answer is the same if the day was not closed, for example because another admin
was faster.

No special errors.

## Read the code

1. [AdminDeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/AdminDeliveryController.java) `openDay`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `openDay`, `findOpenDays`
