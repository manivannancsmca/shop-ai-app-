# Remove a product from the cart

`DELETE /api/cart/items/{productId}`

Takes one product out of the cart, with all its pieces. If the product is not in the cart, nothing happens and the
answer is still `200`. So a second click does no harm.

| | |
|---|---|
| Who can call it | Everybody. A guest has a cart too, with a random id in a cookie |
| Called from | [cartHooks.js](../../../frontend/src/features/cart/cartHooks.js) |
| Service | `cart-service` (8103), Redis |
| Limit | 120 calls per minute (route `cart`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `productId` | The id of the product |
| Cookie | `guest_cart` | Only for guests |

There is no body. To buy fewer pieces, use [PUT /api/cart/items/{productId}](put-cart-items-productid.md).

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CartController
    participant S as CartService
    participant R as Redis
    B->>C: DELETE /api/cart/items/16
    alt No login and no cookie
        C-->>B: 200 with an empty cart
    end
    C->>S: removeItem(cart, product)
    S->>R: Remove this product from the cart
    S->>R: Read the rest of the cart and the copies of the products
    S-->>C: Cart
    C-->>B: 200 with the cart
```

This call does not start the expiry time of the cart again, and it does not change the cookie.

## Answer

`200 OK` with the rest of the cart, in the same form as [GET /api/cart](get-cart.md):

```json
{
  "items": [],
  "total": 0
}
```

| Status | Code | When |
|---|---|---|
| 503 | `CART_NOT_AVAILABLE` | Redis does not answer |

## Read the code

1. [CartController](../../../services/cart-service/src/main/java/com/shop/cart/api/CartController.java) `removeItem`
2. [CartService](../../../services/cart-service/src/main/java/com/shop/cart/application/CartService.java) `removeItem`, `getCart`
3. [CartRepository](../../../services/cart-service/src/main/java/com/shop/cart/application/CartRepository.java) `removeItems`
