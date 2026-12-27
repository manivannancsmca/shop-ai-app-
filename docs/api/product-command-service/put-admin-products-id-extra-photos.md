# Change the order of the extra photos

`PUT /api/admin/products/{id}/extra-photos`

Sends all extra photos of a product in the new order. Two equal calls give the same result. The call cannot add or remove
a photo.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [ExtraPhotosBox.jsx](../../../frontend/src/features/admin/ExtraPhotosBox.jsx) (the button "Move forward") |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Body | `photoIds` | Required, up to 20 ids. It must have all extra photos of the product, each one once |

```json
{
  "photoIds": [
    "9e8d7c6b-5a49-4838-a726-1504f3e2d1c0",
    "2f1c9a34-6f0b-4c0e-9b1d-5a7e8c9d0b12"
  ]
}
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ExtraPhotoController
    participant S as ExtraPhotoService
    participant D as MySQL (product_command)
    B->>C: PUT /api/admin/products/16/extra-photos
    C->>S: changeOrder(product, photoIds)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The product is retired
        S-->>B: 409 PRODUCT_RETIRED
    end
    S->>D: Read the extra photos
    alt The list has other photos than the database
        S-->>B: 409 PHOTOS_CHANGED, and nothing is saved
    end
    S->>D: Save the new place of each photo
    C-->>B: 204 No Content
```

`PHOTOS_CHANGED` does the work of a version number here: another admin just added or removed a photo, and this admin did
not see it yet.

## Answer

`204 No Content`, without a body.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |
| 409 | `PRODUCT_RETIRED` | We no longer sell the product, so nobody can change it |
| 409 | `PHOTOS_CHANGED` | The ids are not exactly the extra photos of this product. Load the list again |

## Read the code

1. [ExtraPhotoController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ExtraPhotoController.java) `changeOrder`
2. [ChangePhotoOrderRequest](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ChangePhotoOrderRequest.java) `photoIds`
3. [ExtraPhotoService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ExtraPhotoService.java) `changeOrder`
