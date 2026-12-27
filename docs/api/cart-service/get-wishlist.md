# Show the wishlist

`GET /api/wishlist`

Gives the products that a customer likes, but does not buy yet. The newest one comes first. Guests have no wishlist.

| | |
|---|---|
| Who can call it | A customer |
| Called from | [wishlistHooks.js](../../../frontend/src/features/wishlist/wishlistHooks.js) |
| Service | `cart-service` (8103), Redis |
| Limit | 120 calls per minute (route `cart`) |

## Request

Nothing. The customer comes from the token.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as WishlistController
    participant S as WishlistService
    participant R as Redis
    B->>C: GET /api/wishlist
    C->>S: getProducts(customer)
    S->>R: Read the product ids, the newest first
    loop Every product id
        S->>R: Read the copy of the product
    end
    S->>S: Leave out products without a copy
    S-->>C: Products
    C-->>B: 200 with the list
```

A wishlist has no expiry time. The names and prices come from the same copy in Redis as in the cart.

## Answer

`200 OK`. Without a wishlist, `items` is empty.

```json
{
  "items": [
    { "productId": 16, "name": "Potato Chips", "price": 50.00, "canBeBought": true, "photoId": null }
  ]
}
```

A product that the shop does not sell any more stays in the list, with `canBeBought: false`.

| Status | Code | When |
|---|---|---|
| 503 | `CART_NOT_AVAILABLE` | Redis does not answer. The wishlist uses the same code as the cart |

## Read the code

1. [WishlistController](../../../services/cart-service/src/main/java/com/shop/cart/api/WishlistController.java) `get`
2. [WishlistService](../../../services/cart-service/src/main/java/com/shop/cart/application/WishlistService.java) `getProducts`
3. [WishlistRepository](../../../services/cart-service/src/main/java/com/shop/cart/application/WishlistRepository.java) `find`
