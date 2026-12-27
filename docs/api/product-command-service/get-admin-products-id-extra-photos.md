# List the extra photos of a product for the admin

`GET /api/admin/products/{id}/extra-photos`

Gives the ids of all photos after the main photo. It works for every product, also for a draft. Customers use
[GET /api/product-photos/extra](get-product-photos-extra.md).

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

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ExtraPhotoController
    participant S as ExtraPhotoService
    participant D as MySQL (product_command)
    B->>C: GET /api/admin/products/16/extra-photos
    C->>S: getPhotoIds(product)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Read the extra photos in their order
    S-->>C: Photo ids
    C-->>B: 200 with the ids
```

## Answer

`200 OK` with the ids, at most 4. The first one is the first one on the product page, after the main photo.

```json
[
  "2f1c9a34-6f0b-4c0e-9b1d-5a7e8c9d0b12",
  "9e8d7c6b-5a49-4838-a726-1504f3e2d1c0"
]
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |

## Read the code

1. [ExtraPhotoController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ExtraPhotoController.java) `list`
2. [ExtraPhotoService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ExtraPhotoService.java) `getPhotoIds`
3. [ExtraPhoto](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/ExtraPhoto.java)
