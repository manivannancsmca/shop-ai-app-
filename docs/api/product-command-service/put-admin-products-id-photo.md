# Set or replace the main photo of a product

`PUT /api/admin/products/{id}/photo`

The main photo is the one in the search and in the cart. More photos have their own address, see
[POST /api/admin/products/{id}/extra-photos](post-admin-products-id-extra-photos.md). A new photo always gets a new id,
and the old photo is deleted.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [EditProduct.jsx](../../../frontend/src/features/admin/EditProduct.jsx) (`PhotoBox`). [shrinkPhoto.js](../../../frontend/src/features/admin/shrinkPhoto.js) makes the photo smaller first |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

The body is a form with a file (`multipart/form-data`) and not JSON. So the version is in the address.

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Address | `?version=` | Required. The version that the admin saw on the screen |
| Form | `file` | Required. A JPEG or PNG file, up to 2 MB and up to 2000 x 2000 pixels |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductCommandController
    participant S as ProductCommandService
    participant P as PhotoCleaner
    participant D as MySQL (product_command)
    B->>C: PUT /api/admin/products/16/photo?version=3
    opt The file has more than 2 MB
        C-->>B: 413 PHOTO_TOO_BIG (Spring stops it before our code)
    end
    C->>S: changePhoto(id, version, file)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The version is not the same
        S-->>B: 409 STALE_VERSION
    end
    S->>P: Read the picture and write a new JPEG
    alt Not a JPEG or PNG, or too many pixels
        P-->>B: 409 NOT_A_PHOTO or PHOTO_TOO_BIG
    end
    S->>D: Save the new photo with a new random id
    alt The product is retired
        S-->>B: 409 PRODUCT_RETIRED, and nothing is saved
    end
    S->>D: Save the product with the new photo id
    opt Customers can see the product (PUBLISHED)
        S->>D: Save the event ProductUpdated
    end
    S->>D: Delete the old photo, if there was one
    Note over S,D: All of this is one transaction
    C-->>B: 200 with the product
```

We never save the file that somebody sent. The new JPEG has no hidden data, for example the place of the photo.

## Answer

`200 OK` with the whole product, its new `photoId` and its new `version`:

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
  "photoId": "7c0f7f0e-1f5b-4a55-8d3c-0a4e5b6c7d8e",
  "version": 4
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |
| 409 | `STALE_VERSION` | Somebody else changed the product after this admin opened it. Load it again |
| 409 | `NOT_A_PHOTO` | The file is broken, or it is not a JPEG or PNG |
| 409 | `PHOTO_TOO_BIG` | More than 2000 pixels on one side |
| 409 | `PRODUCT_RETIRED` | We no longer sell the product, so nobody can change it |
| 413 | `PHOTO_TOO_BIG` | The file has more than 2 MB |

## After the answer

Only for a published product: the event `ProductUpdated` brings the new `photoId` to the search and to the cart.
The event has only the id, because a picture is too big for Kafka. See [Events](../events.md).

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `changePhoto`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `changePhoto`, `replacePhoto`, `saveAndTellOthers`
3. [PhotoCleaner](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/PhotoCleaner.java) `clean`
4. [ApiExceptionHandler](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ApiExceptionHandler.java) `handleMaxUploadSizeExceededException`
