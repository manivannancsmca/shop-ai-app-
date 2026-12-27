# Remove the main photo of a product

`DELETE /api/admin/products/{id}/photo`

Deletes the main photo. Then the website shows a drawing. The other photos of the product stay.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [EditProduct.jsx](../../../frontend/src/features/admin/EditProduct.jsx) (`PhotoBox`), with `useProductChange` in [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Address | `?version=` | Required. The version that the admin saw on the screen |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductCommandController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    B->>C: DELETE /api/admin/products/16/photo?version=4
    C->>S: removePhoto(id, version)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The version is not the same
        S-->>B: 409 STALE_VERSION
    else The product is retired
        S-->>B: 409 PRODUCT_RETIRED
    end
    S->>D: Save the product without a photo id
    opt Customers can see the product (PUBLISHED)
        S->>D: Save the event ProductUpdated
    end
    S->>D: Delete the photo, if there was one
    Note over S,D: All of this is one transaction
    S-->>C: Product
    C-->>B: 200 with the product
```

A product without a photo is no error. The answer is then also `200`.

## Answer

`200 OK` with the whole product. The `photoId` is now `null`:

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
  "status": "PUBLISHED",
  "attributes": { "Pack": "150 g" },
  "photoId": null,
  "version": 5
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |
| 409 | `STALE_VERSION` | Somebody else changed the product after this admin opened it. Load it again |
| 409 | `PRODUCT_RETIRED` | We no longer sell the product, so nobody can change it |

## After the answer

Only for a published product: the event `ProductUpdated` tells the search and the cart that there is no photo any more.
See [Events](../events.md).

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `removePhoto`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `removePhoto`, `replacePhoto`, `saveAndTellOthers`
3. [Product](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Product.java) `changePhoto`
