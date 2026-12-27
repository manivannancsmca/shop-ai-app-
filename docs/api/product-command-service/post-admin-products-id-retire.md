# Stop selling a product

`POST /api/admin/products/{id}/retire`

Takes a product out of the shop: `PUBLISHED` becomes `RETIRED`. Nobody can undo this, and nobody can change the details,
the price or the photos after it. The product is not deleted, so old orders can still show its photo.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [EditProduct.jsx](../../../frontend/src/features/admin/EditProduct.jsx) (`StatusBox`), [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) (takes the old gadgets out) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Body | `version` | Required. The version that the admin saw on the screen |

```json
{ "version": 4 }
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
    B->>C: POST /api/admin/products/16/retire
    C->>S: retire(id, version)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The version is not the same
        S-->>B: 409 STALE_VERSION
    else The product is not published
        S-->>B: 409 PRODUCT_NOT_PUBLISHED
    end
    S->>D: Save the status RETIRED and the event ProductRetired, in one transaction
    S-->>C: Product
    C-->>B: 200 with the product
```

A draft cannot be retired. Only a published product can.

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
  "price": 50.0000,
  "currency": "INR",
  "status": "RETIRED",
  "attributes": { "Pack": "150 g" },
  "photoId": null,
  "version": 5
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |
| 409 | `STALE_VERSION` | Somebody else changed the product after this admin opened it. Load it again |
| 409 | `PRODUCT_NOT_PUBLISHED` | The product is a draft, or it is already retired |

## After the answer

The event `ProductRetired` tells the other services: the search does not show the product any more, the cart says that it
cannot be bought, and the stock list knows that it is not sold. See [Events](../events.md).
A new quote refuses the product at once, because [GET /internal/products](get-internal-products.md) leaves it out.

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `retire`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `retire`, `findProductForChange`, `saveAndTellOthers`
3. [Product](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Product.java) `retire`
4. [ProductEventService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductEventService.java) `saveEvent`
