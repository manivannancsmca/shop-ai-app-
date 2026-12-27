# Add a product to the wishlist

`PUT /api/wishlist/items/{productId}`

Puts one product on the wishlist of the customer. Two equal calls give the same list: a product that is already there
keeps its place.

| | |
|---|---|
| Who can call it | A customer |
| Called from | [WishlistButton.jsx](../../../frontend/src/features/wishlist/WishlistButton.jsx), with [wishlistHooks.js](../../../frontend/src/features/wishlist/wishlistHooks.js) |
| Service | `cart-service` (8103), Redis |
| Limit | 120 calls per minute (route `cart`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `productId` | The id of a product that the shop sells now |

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
    B->>C: PUT /api/wishlist/items/16
    C->>S: add(customer, product)
    S->>R: Read the copy of the product
    alt No such product, or not sold any more
        S-->>B: 404 NOT_FOUND
    end
    S->>R: Read the wishlist
    alt New product, but the list has 50 products
        S-->>B: 409 WISHLIST_FULL
    end
    S->>R: Add the product with the time of now, if it is not there yet
    S->>R: Read the wishlist and the copies of the products
    S-->>C: Products
    C-->>B: 200 with the list
```

## Answer

`200 OK` with the whole list, the newest product first:

```json
{
  "items": [
    { "productId": 16, "name": "Potato Chips", "price": 50.00, "canBeBought": true, "photoId": null },
    { "productId": 21, "name": "Green Tea", "price": 120.00, "canBeBought": true, "photoId": null }
  ]
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist, or the shop does not sell it any more |
| 409 | `WISHLIST_FULL` | The wishlist already has 50 products |
| 503 | `CART_NOT_AVAILABLE` | Redis does not answer. The wishlist uses the same code as the cart |

## After the answer

If the product gets cheaper later, `cart-service` sends the event `PriceDropped`, and the customer gets an email.
See [Events](../events.md).

## Read the code

1. [WishlistController](../../../services/cart-service/src/main/java/com/shop/cart/api/WishlistController.java) `add`
2. [WishlistService](../../../services/cart-service/src/main/java/com/shop/cart/application/WishlistService.java) `add`, `getProducts`
3. [WishlistRepository](../../../services/cart-service/src/main/java/com/shop/cart/application/WishlistRepository.java) `add`
4. [ProductCopyService](../../../services/cart-service/src/main/java/com/shop/cart/application/ProductCopyService.java) `apply` (later, when the price changes)
