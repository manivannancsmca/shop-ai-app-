# Remove a product from the wishlist

`DELETE /api/wishlist/items/{productId}`

Takes one product off the wishlist of the customer. If the product is not there, nothing happens and the answer is still
`200`.

| | |
|---|---|
| Who can call it | A customer |
| Called from | [WishlistButton.jsx](../../../frontend/src/features/wishlist/WishlistButton.jsx), [WishlistPage.jsx](../../../frontend/src/features/wishlist/WishlistPage.jsx), both with [wishlistHooks.js](../../../frontend/src/features/wishlist/wishlistHooks.js) |
| Service | `cart-service` (8103), Redis |
| Limit | 120 calls per minute (route `cart`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `productId` | The id of the product. It can also be a product that is not sold any more |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as WishlistController
    participant S as WishlistService
    participant R as Redis
    B->>C: DELETE /api/wishlist/items/16
    C->>S: remove(customer, product)
    S->>R: Remove the product from the wishlist
    S->>R: Read the rest of the list and the copies of the products
    S-->>C: Products
    C-->>B: 200 with the list
```

## Answer

`200 OK` with the rest of the list:

```json
{
  "items": [
    { "productId": 21, "name": "Green Tea", "price": 120.00, "canBeBought": true, "photoId": null }
  ]
}
```

| Status | Code | When |
|---|---|---|
| 503 | `CART_NOT_AVAILABLE` | Redis does not answer. The wishlist uses the same code as the cart |

## Read the code

1. [WishlistController](../../../services/cart-service/src/main/java/com/shop/cart/api/WishlistController.java) `remove`
2. [WishlistService](../../../services/cart-service/src/main/java/com/shop/cart/application/WishlistService.java) `remove`, `getProducts`
3. [WishlistRepository](../../../services/cart-service/src/main/java/com/shop/cart/application/WishlistRepository.java) `remove`
