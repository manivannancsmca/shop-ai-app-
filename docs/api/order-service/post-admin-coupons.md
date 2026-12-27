# Create a coupon

`POST /api/admin/coupons`

An admin creates a code that makes orders cheaper, by some percent or by a fixed amount. Nobody can change a coupon
later, only [stop](post-admin-coupons-id-stop.md) it and create a new one.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [NewCoupon.jsx](../../../frontend/src/features/admin/NewCoupon.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `code` | Required, 4 to 20 letters and numbers. We save it in capital letters |
| Body | `percent` | 1 to 90. Send `percent` or `amount`, not both |
| Body | `amount` | In rupees, 1 to 1000000, up to 2 decimals. It must be lower than `minimumTotal` |
| Body | `minimumTotal` | Required, 0 to 10000000, up to 2 decimals. The products must cost at least this much |
| Body | `maxUses` | Required, 1 to 1000000. For all customers together. Each customer can use a coupon only once |
| Body | `lastDay` | Required, today or later |
| Body | `firstDay` | Can be missing: the coupon is valid at once |
| Body | `customerId` | Can be missing: for all customers. Up to 50 characters. There is no check if this customer exists |
| Body | `category` | Can be missing or empty: for all products. Up to 100 characters. Small letters are fine |

```json
{
  "code": "SAVE10",
  "percent": 10,
  "minimumTotal": 100,
  "maxUses": 500,
  "firstDay": "2026-12-27",
  "lastDay": "2027-01-31",
  "category": "Bakery"
}
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminCouponController
    participant S as CouponService
    participant D as MySQL (orders)
    participant P as product-command-service
    B->>C: POST /api/admin/coupons
    C->>S: create(code, customer, category, ...)
    S->>D: Is there already a coupon with this code?
    alt Yes
        S-->>B: 409 COUPON_ALREADY_EXISTS
    end
    opt With a category
        S->>P: GET /internal/categories
        alt No answer
            S-->>B: 503 SERVICE_UNAVAILABLE
        else There is no such category
            S-->>B: 409 COUPON_CATEGORY_UNKNOWN
        end
    end
    S->>S: Check the discount and the days
    alt Something does not fit together
        S-->>B: 409 with the reason
    end
    S->>D: Save the coupon
    S-->>C: Coupon
    C->>S: countUses(coupon)
    S->>D: Count the orders with this code
    C-->>B: 201 Created with the coupon
```

A discount is never as high as the whole order: at most 90 percent, or an amount below the minimum order. So there is
always something to pay.

## Answer

`201 Created`. The coupon works at once, or from `firstDay` on. The shop does not send the code to anybody.

```json
{
  "id": 5,
  "code": "SAVE10",
  "customerId": null,
  "category": "Bakery",
  "percent": 10,
  "amount": null,
  "minimumTotal": 100,
  "uses": 0,
  "maxUses": 500,
  "firstDay": "2026-12-27",
  "lastDay": "2027-01-31",
  "active": true,
  "version": 0
}
```

| Status | Code | When |
|---|---|---|
| 409 | `COUPON_ALREADY_EXISTS` | There is a coupon with this code, maybe an old one |
| 409 | `COUPON_CATEGORY_UNKNOWN` | There is no category with this name |
| 409 | `COUPON_DISCOUNT_WRONG` | The request has both `percent` and `amount`, or none of them |
| 409 | `COUPON_AMOUNT_TOO_HIGH` | `amount` is not lower than `minimumTotal` |
| 409 | `COUPON_DAYS_WRONG` | `firstDay` is after `lastDay` |
| 409 | `DATA_CONFLICT` | Two admins saved the same code at the same moment |
| 503 | `SERVICE_UNAVAILABLE` | `product-command-service` does not answer. Only with a category |

## Read the code

1. [AdminCouponController](../../../services/order-service/src/main/java/com/shop/order/api/AdminCouponController.java) `create`
2. [CreateCouponRequest](../../../services/order-service/src/main/java/com/shop/order/api/CreateCouponRequest.java): the rules for the fields
3. [CouponService](../../../services/order-service/src/main/java/com/shop/order/application/CouponService.java) `create`, `findCategory`
4. [Coupon](../../../services/order-service/src/main/java/com/shop/order/domain/Coupon.java): the constructor has the other rules, `reserveFor`
5. [HttpProductClient](../../../services/order-service/src/main/java/com/shop/order/infrastructure/HttpProductClient.java) `getCategoryNames`
