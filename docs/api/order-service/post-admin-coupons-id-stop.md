# Stop a coupon

`POST /api/admin/coupons/{id}/stop`

From now on, nobody can use the coupon. It works at once, also for a customer who already has the coupon in the cart or
in an offer. Orders that are already placed keep their discount.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminCouponsPage.jsx](../../../frontend/src/features/admin/AdminCouponsPage.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the coupon, a number. It is not the code |
| Body | `version` | Required. The `version` from the [list](get-admin-coupons.md) that the admin sees |

```json
{ "version": 0 }
```

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminCouponController
    participant S as CouponService
    participant D as MySQL (orders)
    B->>C: POST /api/admin/coupons/5/stop
    C->>S: stop(id, version)
    S->>D: Read the coupon
    alt No such coupon
        S-->>B: 404 NOT_FOUND
    else Another version: somebody changed it
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save it with active = false
    S-->>C: Coupon with the new version
    C->>S: countUses(coupon)
    S->>D: Count the orders with this code
    C-->>B: 200 with the coupon
```

After this, the [preview](post-coupons-code-preview.md), a new [offer](post-quotes.md) and a new
[order](post-orders.md) with this coupon get `409 COUPON_NOT_VALID`.

## Answer

`200 OK` with the coupon and its new `version`. A coupon that is already stopped gives no error, and its version stays
the same.

```json
{
  "id": 5,
  "code": "SAVE10",
  "customerId": null,
  "category": null,
  "percent": 10,
  "amount": null,
  "minimumTotal": 100.00,
  "uses": 12,
  "maxUses": 500,
  "firstDay": "2026-12-01",
  "lastDay": "2026-12-31",
  "active": false,
  "version": 1
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no coupon with this id |
| 409 | `STALE_VERSION` | Another admin changed the coupon in the meantime. Load the list again |

## Read the code

1. [AdminCouponController](../../../services/order-service/src/main/java/com/shop/order/api/AdminCouponController.java) `stop`
2. [CouponService](../../../services/order-service/src/main/java/com/shop/order/application/CouponService.java) `stop`, `findForChange`
3. [Coupon](../../../services/order-service/src/main/java/com/shop/order/domain/Coupon.java) `stop`, `check`
