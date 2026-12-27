# Start a coupon again

`POST /api/admin/coupons/{id}/start`

Customers can use a stopped coupon again. The days do not change: a coupon that is too old stays too old, also after
this call. There is no error for it.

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
{ "version": 1 }
```

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminCouponController
    participant S as CouponService
    participant D as MySQL (orders)
    B->>C: POST /api/admin/coupons/5/start
    C->>S: start(id, version)
    S->>D: Read the coupon
    alt No such coupon
        S-->>B: 404 NOT_FOUND
    else Another version: somebody changed it
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save it with active = true
    S-->>C: Coupon with the new version
    C->>S: countUses(coupon)
    S->>D: Count the orders with this code
    C-->>B: 200 with the coupon
```

The old uses still count. A customer who used the coupon before cannot use it a second time.

## Answer

`200 OK` with the coupon and its new `version`. A coupon that is already active gives no error, and its version stays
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
  "active": true,
  "version": 2
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no coupon with this id |
| 409 | `STALE_VERSION` | Another admin changed the coupon in the meantime. Load the list again |

## Read the code

1. [AdminCouponController](../../../services/order-service/src/main/java/com/shop/order/api/AdminCouponController.java) `start`
2. [CouponService](../../../services/order-service/src/main/java/com/shop/order/application/CouponService.java) `start`, `findForChange`
3. [Coupon](../../../services/order-service/src/main/java/com/shop/order/domain/Coupon.java) `start`, `check`
