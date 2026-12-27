# Change the price of a product

`PUT /api/admin/products/{id}/price`

Sets a new price. A new quote uses it at once. The search and the cart show it a few seconds later.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [EditProduct.jsx](../../../frontend/src/features/admin/EditProduct.jsx) (`PriceForm`), with `useProductChange` in [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Body | `version` | Required. The version that the admin saw on the screen |
| Body | `price` | Required, more than 0, at most 2 digits after the point. In rupees |

```json
{ "version": 3, "price": 45.00 }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductCommandController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    B->>C: PUT /api/admin/products/16/price
    C->>S: changePrice(id, version, price)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The version is not the same
        S-->>B: 409 STALE_VERSION
    else The product is retired
        S-->>B: 409 PRODUCT_RETIRED
    end
    S->>D: Save the price
    opt Customers can see the product (PUBLISHED)
        S->>D: Save the event PriceChanged in the same transaction
    end
    S-->>C: Product
    C-->>B: 200 with the product
```

## Answer

`200 OK` with the whole product and its new `version`:

```json
{
  "id": 16,
  "sku": "CHIPS-1",
  "name": "Potato Chips",
  "description": "Thin and crispy, with a little salt.",
  "brand": "Test Brand",
  "categoryId": 12,
  "category": "Snacks & Chocolates",
  "price": 45.00,
  "currency": "INR",
  "status": "PUBLISHED",
  "attributes": { "Pack": "150 g" },
  "photoId": null,
  "version": 4
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |
| 409 | `STALE_VERSION` | Somebody else changed the product after this admin opened it. Load it again |
| 409 | `PRODUCT_RETIRED` | We no longer sell the product, so nobody can change it |

## After the answer

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant P as product-command-service
    participant K as Kafka
    participant Q as product-query-service
    participant C as cart-service
    participant N as notification-service
    P->>K: PriceChanged (only for a published product)
    par
        K->>Q: Save the new price in Elasticsearch
    and
        K->>C: Save the new price for the cart
        opt The price is lower, and the product is on a wishlist
            C->>K: PriceDropped for each of these customers
            K->>N: Send an email
        end
    end
```

`inventory-service` reads the event too, but it does not keep the price. See [Events](../events.md).
A quote does not wait for the event: `order-service` asks for the price with
[GET /internal/products](get-internal-products.md).

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `changePrice`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `changePrice`, `findProductForChange`, `saveAndTellOthers`
3. [Product](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Product.java) `changePrice`
4. [ProductEventService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductEventService.java) `saveEvent`
5. [ProductCopyService](../../../services/cart-service/src/main/java/com/shop/cart/application/ProductCopyService.java) `apply` in `cart-service`
