# List the extra photos of a product for customers

`GET /api/product-photos/extra`

Gives the ids of the photos after the main photo, in the right order. The main photo is not in the list, because the
product already has its id (`photoId`). The picture itself comes from
[GET /api/product-photos/{photoId}](get-product-photos-photoid.md).

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | `useExtraPhotoIds` in [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js), for [ProductGallery.jsx](../../../frontend/src/features/catalogue/ProductGallery.jsx) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 600 calls per minute, at most 300 at once (route `product-photos`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?productId=` | Required. The id of the product |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ExtraPhotoController
    participant S as ExtraPhotoService
    participant D as MySQL (product_command)
    B->>C: GET /api/product-photos/extra?productId=16
    C->>S: getPublishedPhotoIds(product)
    S->>D: Read the product
    alt No such product, or it is not PUBLISHED
        S-->>B: 200 with an empty list
    end
    S->>D: Read the extra photos in their order
    S-->>C: Photo ids
    C-->>B: 200 with the ids
```

## Answer

`200 OK` with the ids, at most 4:

```json
[
  "2f1c9a34-6f0b-4c0e-9b1d-5a7e8c9d0b12",
  "9e8d7c6b-5a49-4838-a726-1504f3e2d1c0"
]
```

No special errors. A product that does not exist gives an empty list and not 404.

## Read the code

1. [ExtraPhotoController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ExtraPhotoController.java) `listForCustomers`
2. [ExtraPhotoService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ExtraPhotoService.java) `getPublishedPhotoIds`, `getPhotoIds`
3. [ExtraPhotoRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ExtraPhotoRepository.java) `findByProductIdOrderByPositionAscIdAsc`
