# Add an extra photo to a product

`POST /api/admin/products/{id}/extra-photos`

Adds one more photo for the product page, for example the back side. The new photo is the last one. A product can have
4 extra photos. The main photo has its own address, see
[PUT /api/admin/products/{id}/photo](put-admin-products-id-photo.md).

| | |
|---|---|
| Who can call it | An admin |
| Called from | [ExtraPhotosBox.jsx](../../../frontend/src/features/admin/ExtraPhotosBox.jsx). [shrinkPhoto.js](../../../frontend/src/features/admin/shrinkPhoto.js) makes the photo smaller first |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

The body is a form with a file (`multipart/form-data`) and not JSON.

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Form | `file` | Required. A JPEG or PNG file, up to 2 MB and up to 2000 x 2000 pixels |

There is no `version` here, because a new photo does not overwrite the work of another admin.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ExtraPhotoController
    participant S as ExtraPhotoService
    participant P as PhotoCleaner
    participant D as MySQL (product_command)
    B->>C: POST /api/admin/products/16/extra-photos
    opt The file has more than 2 MB
        C-->>B: 413 PHOTO_TOO_BIG (Spring stops it before our code)
    end
    C->>S: add(product, file)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The product is retired
        S-->>B: 409 PRODUCT_RETIRED
    end
    S->>D: Read the extra photos
    alt There are already 4
        S-->>B: 409 TOO_MANY_PHOTOS
    end
    S->>P: Read the picture and write a new JPEG
    alt Not a JPEG or PNG, or too many pixels
        P-->>B: 409 NOT_A_PHOTO or PHOTO_TOO_BIG
    end
    S->>D: Save the photo, and its place after the last one
    S-->>C: Id of the photo
    C-->>B: 201 Created with the id
```

There is no event, because only the product page shows these photos, and it asks this service.

## Answer

`201 Created`:

```json
{ "productId": 16, "photoId": "2f1c9a34-6f0b-4c0e-9b1d-5a7e8c9d0b12" }
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |
| 409 | `PRODUCT_RETIRED` | We no longer sell the product, so nobody can change it |
| 409 | `TOO_MANY_PHOTOS` | The product already has 4 extra photos |
| 409 | `NOT_A_PHOTO` | The file is broken, or it is not a JPEG or PNG |
| 409 | `PHOTO_TOO_BIG` | More than 2000 pixels on one side |
| 413 | `PHOTO_TOO_BIG` | The file has more than 2 MB |

## Read the code

1. [ExtraPhotoController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ExtraPhotoController.java) `add`
2. [ExtraPhotoService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ExtraPhotoService.java) `add`
3. [PhotoCleaner](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/PhotoCleaner.java) `clean`
4. [ApiExceptionHandler](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ApiExceptionHandler.java) `handleMaxUploadSizeExceededException`
