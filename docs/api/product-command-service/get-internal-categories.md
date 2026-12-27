# Give the names of all categories to another service

`GET /internal/categories`

`order-service` asks for the names before it saves a coupon for one category. A coupon for a category that does not exist
would fit no product.

| | |
|---|---|
| Who can call it | Only our own services, with the role `SERVICE` |
| Called from | [HttpProductClient](../../../services/order-service/src/main/java/com/shop/order/infrastructure/HttpProductClient.java) of `order-service`, for [POST /api/admin/coupons](../order-service/post-admin-coupons.md) |
| Service | `product-command-service` (8101), MySQL |
| Limit | None, it does not go through the gateway |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant O as order-service
    participant C as InternalProductController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    O->>C: GET /internal/categories
    C->>S: listCategories()
    S->>D: Read all categories, sorted by name
    S-->>C: Categories
    C-->>O: 200 with the names
```

`order-service` asks only if the new coupon has a category.

## Answer

`200 OK` with only the names. The admin forms get the ids too, see
[GET /api/admin/categories](get-admin-categories.md).

```json
["Bakery", "Beverages", "Snacks & Chocolates"]
```

No special errors.

## Read the code

1. [InternalProductController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/InternalProductController.java) `getCategoryNames`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `listCategories`
3. [CouponService](../../../services/order-service/src/main/java/com/shop/order/application/CouponService.java) `create`, `findCategory` in `order-service`
