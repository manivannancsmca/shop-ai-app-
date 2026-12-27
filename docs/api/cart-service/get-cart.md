# Show the cart

`GET /api/cart`

Gives all products in the cart, with the name, price and photo of now. It works for customers and for guests.
A cart that does not exist is just empty, so there is no 404.

| | |
|---|---|
| Who can call it | Everybody. A guest has a cart too, with a random id in a cookie |
| Called from | [cartHooks.js](../../../frontend/src/features/cart/cartHooks.js), [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (order again), and [wishlistHooks.js](../../../frontend/src/features/wishlist/wishlistHooks.js) (move the whole wishlist) |
| Service | `cart-service` (8103), Redis |
| Limit | 120 calls per minute (route `cart`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Cookie | `guest_cart` | Only for guests. [PUT /api/cart/items/{productId}](put-cart-items-productid.md) makes it |

With a login, the id of the customer in the token counts, and not the cookie.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CartController
    participant S as CartService
    participant R as Redis
    B->>C: GET /api/cart
    alt No login and no cookie
        C-->>B: 200 with an empty cart
    end
    C->>S: getCart(cart of the customer or of the cookie)
    S->>R: Read the product ids and quantities
    loop Every product in the cart
        S->>R: Read the copy of the product
    end
    S->>S: Leave out products without a copy
    S-->>C: Cart
    C-->>B: 200 with the cart
```

The names and prices come from a copy in Redis. The events of `product-command-service` keep it fresh, see
[Events](../events.md). Reading the cart does not start its expiry time again.

## Answer

`200 OK`, sorted by product id:

```json
{
  "items": [
    { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 2, "canBeBought": true, "photoId": null },
    { "productId": 21, "sku": "TEA-1", "name": "Green Tea", "price": 120.00, "quantity": 1, "canBeBought": false, "photoId": null }
  ],
  "total": 100.00
}
```

`canBeBought` is `false` when the shop does not sell the product any more. It stays in the cart, but it does not
count in `total`. The price is only for information. The real price comes from the quote, see
[POST /api/quotes](../order-service/post-quotes.md).

| Status | Code | When |
|---|---|---|
| 503 | `CART_NOT_AVAILABLE` | Redis does not answer |

## Read the code

1. [CartController](../../../services/cart-service/src/main/java/com/shop/cart/api/CartController.java) `get`, `cartId`
2. [CartService](../../../services/cart-service/src/main/java/com/shop/cart/application/CartService.java) `getCart`
3. [CartRepository](../../../services/cart-service/src/main/java/com/shop/cart/application/CartRepository.java) `find`
4. [Cart](../../../services/cart-service/src/main/java/com/shop/cart/domain/Cart.java) `getTotal`
