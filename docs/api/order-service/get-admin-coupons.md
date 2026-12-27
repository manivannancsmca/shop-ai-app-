# List the coupons

`GET /api/admin/coupons`

Gives one page of all coupons, also the stopped and the old ones. For each coupon, the admin sees how many orders
used it.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminCouponsPage.jsx](../../../frontend/src/features/admin/AdminCouponsPage.jsx), [ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx) (Ask Kadai for admins) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Query | `q` | A part of the code. Small letters are fine. Up to 200 characters. Empty: all coupons |
| Query | `from`, `to` | Days, for example `2026-12-31`. Only coupons with their last day in this time. Both days are included |
| Query | `sort` | `code`, `minimumTotal` or `lastDay`. Without it, the newest coupon comes first |
| Query | `desc` | `true` turns the order around. It counts only together with `sort`. Default `false` |
| Query | `page` | The first page is 0. Default 0 |
| Query | `size` | 1 to 100. Default 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminCouponController
    participant S as CouponService
    participant D as MySQL (orders)
    B->>C: GET /api/admin/coupons?q=save&page=0
    C->>S: list(text, options, page, size)
    alt The list has no such order in "sort"
        S-->>B: 400
    end
    S->>D: Read one page of coupons
    S-->>C: Page of coupons
    loop For each coupon on the page
        C->>S: countUses(coupon)
        S->>D: Count the orders with this code. Cancelled orders do not count
    end
    C-->>B: 200 with the list
```

There is no saved number for the uses. We always count the orders, so the number is right after a cancelled order too.

## Answer

`200 OK`. A coupon has `percent` or `amount`, and the other one is `null`.

```json
{
  "coupons": [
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
      "version": 0
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

| Field | `null` means |
|---|---|
| `customerId` | The coupon is for all customers |
| `category` | The coupon is for all products |
| `firstDay` | The coupon was valid at once |

`active` says only if an admin stopped the coupon. A coupon that is too old can still have `active: true`.

| Status | Code | When |
|---|---|---|
| 400 | none | `sort` is not one of the three names |

## Read the code

1. [AdminCouponController](../../../services/order-service/src/main/java/com/shop/order/api/AdminCouponController.java) `list`, `toResponse`
2. [CouponService](../../../services/order-service/src/main/java/com/shop/order/application/CouponService.java) `list`, `countUses`
3. [ListOptions](../../../services/order-service/src/main/java/com/shop/order/application/ListOptions.java) `toSort`
4. [CouponRepository](../../../services/order-service/src/main/java/com/shop/order/application/CouponRepository.java) `findByCodeContainingIgnoreCaseAndLastDayBetween`
