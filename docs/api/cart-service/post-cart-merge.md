# Move the guest cart to the customer

`POST /api/cart/merge`

A guest fills a cart and then signs in. This call moves the products into the cart of the customer.
The website sends it once, right after the login. If it fails, the login is still fine.

| | |
|---|---|
| Who can call it | A customer. The gateway lets everybody through, but `cart-service` checks the role `CUSTOMER` |
| Called from | [AuthProvider.jsx](../../../frontend/src/features/auth/AuthProvider.jsx) (`signIn`) |
| Service | `cart-service` (8103), Redis |
| Limit | 120 calls per minute (route `cart`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Cookie | `guest_cart` | Can be missing. Then there is nothing to move |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CartController
    participant S as CartService
    participant R as Redis
    B->>C: POST /api/cart/merge
    alt No cookie
        C->>S: getCart(customer)
    else With a cookie
        C->>S: mergeGuestCart(guest, customer)
        S->>R: Read the cart of the customer and the cart of the guest
        loop Every product of the guest
            alt New product, but the customer has 10 products
                S->>S: Leave it out
            else There is room
                S->>R: Save the larger of the two quantities, for 30 days
            end
        end
        S->>R: Delete the guest cart
    end
    S->>R: Read the cart of the customer and the copies of the products
    S-->>C: Cart
    C-->>B: 200 with the cart, and delete the cookie
```

- If a product is in both carts, the larger quantity wins. We do not add them, so a second call does no harm.
- A product that does not fit is lost, because the guest cart is deleted. The answer does not say so.
- The guest cart is deleted last. After a crash in the middle, it is still there.

## Answer

`200 OK` with the cart of the customer, in the same form as [GET /api/cart](get-cart.md). The browser also gets the
cookie `guest_cart` with no time left, so it deletes it.

```json
{
  "items": [
    { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 3, "canBeBought": true, "photoId": null }
  ],
  "total": 150.00
}
```

| Status | Code | When |
|---|---|---|
| 503 | `CART_NOT_AVAILABLE` | Redis does not answer |

## Read the code

1. [CartController](../../../services/cart-service/src/main/java/com/shop/cart/api/CartController.java) `merge`, `cookie`
2. [CartService](../../../services/cart-service/src/main/java/com/shop/cart/application/CartService.java) `mergeGuestCart`, `getCart`
3. [SecurityConfig](../../../services/cart-service/src/main/java/com/shop/cart/infrastructure/SecurityConfig.java) `securityFilterChain`
