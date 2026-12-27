# Try a coupon in the cart

`POST /api/coupons/{code}/preview`

Shows the customer in the cart what a coupon does: the discount and the new total. It saves nothing.
[POST /api/quotes](post-quotes.md) checks the coupon again later.

| | |
|---|---|
| Who can call it | A customer, with the token of the browser. An AI application cannot try coupons |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useCoupon`), for [CheckoutForm.jsx](../../../frontend/src/features/orders/CheckoutForm.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 20 calls per minute (route `coupons`), so nobody can guess codes |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `code` | The code of the coupon. Small letters are fine |
| Body | `items` | Required, 1 to 100 products |
| Body | `items[].productId` | Required |
| Body | `items[].quantity` | Required, 1 to 10 |

```json
{ "items": [ { "productId": 16, "quantity": 2 } ] }
```

It is a `POST`, because the products are in the body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CouponController
    participant Q as QuoteService
    participant S as CouponService
    participant D as MySQL (orders)
    participant P as product-command-service
    B->>C: POST /api/coupons/SAVE10/preview
    C->>Q: previewCoupon(customer, items, code)
    Q->>S: find(code)
    S->>D: Read the coupon
    alt No such coupon
        S-->>B: 409 COUPON_NOT_VALID
    end
    Q->>P: GET /internal/products (price and category)
    alt No answer
        Q-->>B: 503 SERVICE_UNAVAILABLE
    end
    Q->>S: check(coupon, customer, items)
    S->>S: Customer, days, category and minimum order
    S->>D: Count the orders with this coupon
    alt The customer cannot use it
        S-->>B: 409 with the reason
    end
    Q->>Q: Calculate the discount
    Q-->>C: Discount and total
    C-->>B: 200 with the result
```

Products that are not sold now are left out, there is no error for them. Orders that were cancelled do not count as a
use of the coupon.

## Answer

`200 OK`. A coupon has `percent` or `amount`, and the other one is `null`. `category` is `null` if the coupon is for all
products. `total` is what the customer pays with the coupon.

```json
{
  "code": "SAVE10",
  "category": null,
  "percent": 10,
  "amount": null,
  "discount": 10.00,
  "total": 90.00
}
```

| Status | Code | When |
|---|---|---|
| 409 | `COUPON_NOT_VALID` | The coupon does not exist, is stopped or too old, or is for another customer. The answer is always the same, so nobody learns more |
| 409 | `COUPON_NOT_STARTED` | The first day of the coupon is later |
| 409 | `COUPON_WRONG_CATEGORY` | No product is from the category of the coupon |
| 409 | `COUPON_MINIMUM_NOT_REACHED` | The products cost too little. For a coupon with a category, only products of this category count |
| 409 | `COUPON_ALREADY_USED` | This customer already has an order with the coupon |
| 409 | `COUPON_USED_UP` | There are already as many orders as allowed |
| 503 | `SERVICE_UNAVAILABLE` | `product-command-service` does not answer |

## Read the code

1. [CouponController](../../../services/order-service/src/main/java/com/shop/order/api/CouponController.java) `preview`
2. [QuoteService](../../../services/order-service/src/main/java/com/shop/order/application/QuoteService.java) `previewCoupon`
3. [CouponService](../../../services/order-service/src/main/java/com/shop/order/application/CouponService.java) `find`, `check`, `countUses`
4. [Coupon](../../../services/order-service/src/main/java/com/shop/order/domain/Coupon.java) `check`, `calculateDiscount`
