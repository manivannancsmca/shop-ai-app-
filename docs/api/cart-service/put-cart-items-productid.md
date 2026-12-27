# Add a product to the cart, or change its quantity

`PUT /api/cart/items/{productId}`

Sets the quantity of one product. Two equal calls give the same cart, so a second click does no harm.
The cart does not reserve any stock.

| | |
|---|---|
| Who can call it | Everybody. A guest has a cart too, with a random id in a cookie |
| Called from | [cartHooks.js](../../../frontend/src/features/cart/cartHooks.js), [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js), and [wishlistHooks.js](../../../frontend/src/features/wishlist/wishlistHooks.js) (move the whole wishlist) |
| Service | `cart-service` (8103), Redis |
| Limit | 120 calls per minute (route `cart`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `productId` | The id of the product |
| Cookie | `guest_cart` | Only for guests. The first call makes it |
| Body | `quantity` | Required, 1 to 10 |

```json
{ "quantity": 2 }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CartController
    participant S as CartService
    participant R as Redis
    B->>C: PUT /api/cart/items/16
    alt With a login
        C->>C: Cart of the customer in the token
    else Guest
        C->>C: Cart of the cookie, or a new random id
    end
    C->>S: setQuantity(cart, product, quantity)
    S->>R: Read the copy of the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else Not sold any more
        S-->>B: 409 PRODUCT_NOT_AVAILABLE
    end
    S->>R: Read the cart
    alt New product, but the cart has 10 products
        S-->>B: 409 CART_FULL
    end
    S->>R: Save the quantity, and start the expiry time again (customer 30 days, guest 7 days)
    S->>R: Read the cart and the products again
    S-->>C: Cart
    C-->>B: 200 with the cart (for a guest also the cookie, for 7 days)
```

The names and prices come from a copy in Redis. The events of `product-command-service` keep it fresh, see
[Events](../events.md).

## Answer

`200 OK` with the whole cart:

```json
{
  "items": [
    { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 2, "canBeBought": true, "photoId": null }
  ],
  "total": 100.00
}
```

The price is only for information. The real price comes from the quote, see
[POST /api/quotes](../order-service/post-quotes.md).

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |
| 409 | `PRODUCT_NOT_AVAILABLE` | The product is no longer sold |
| 409 | `CART_FULL` | The cart already has 10 different products |
| 503 | `CART_NOT_AVAILABLE` | Redis does not answer |

## Read the code

1. [CartController](../../../services/cart-service/src/main/java/com/shop/cart/api/CartController.java) `setQuantity`
2. [CartService](../../../services/cart-service/src/main/java/com/shop/cart/application/CartService.java) `setQuantity`, `getCart`
