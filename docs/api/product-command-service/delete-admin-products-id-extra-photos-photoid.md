# Remove an extra photo

`DELETE /api/admin/products/{id}/extra-photos/{photoId}`

Deletes one extra photo of a product. A second click does no harm: if the photo is already gone, the answer is the same.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [ExtraPhotosBox.jsx](../../../frontend/src/features/admin/ExtraPhotosBox.jsx) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Address | `photoId` | The id of the extra photo. The id of the main photo does nothing here |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ExtraPhotoController
    participant S as ExtraPhotoService
    participant D as MySQL (product_command)
    B->>C: DELETE /api/admin/products/16/extra-photos/2f1c...
    C->>S: remove(product, photo)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The product is retired
        S-->>B: 409 PRODUCT_RETIRED
    end
    S->>D: Is this an extra photo of this product?
    opt Yes
        S->>D: Delete it from the list, and delete the picture
    end
    C-->>B: 204 No Content
```

## Answer

`204 No Content`, without a body.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist. For an unknown photo there is no error |
| 409 | `PRODUCT_RETIRED` | We no longer sell the product, so nobody can change it |

## Read the code

1. [ExtraPhotoController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ExtraPhotoController.java) `remove`
2. [ExtraPhotoService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ExtraPhotoService.java) `remove`
3. [ExtraPhotoRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ExtraPhotoRepository.java) `findByProductIdAndPhotoId`
