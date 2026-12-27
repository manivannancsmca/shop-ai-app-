# Load a photo

`GET /api/product-photos/{photoId}`

Sends the picture itself. It works for main photos and for extra photos. A photo never changes, so the browser keeps it
for a year and does not ask again.

| | |
|---|---|
| Who can call it | Everybody, also without a login. The id is random, so nobody can guess the photo of a draft |
| Called from | [ProductPicture.jsx](../../../frontend/src/shared/ProductPicture.jsx), [ProductGallery.jsx](../../../frontend/src/features/catalogue/ProductGallery.jsx), [ExtraPhotosBox.jsx](../../../frontend/src/features/admin/ExtraPhotosBox.jsx), always as the `src` of an `<img>` |
| Service | `product-command-service` (8101), MySQL |
| Limit | 600 calls per minute, at most 300 at once (route `product-photos`). One page can show 20 photos |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `photoId` | The id of the photo, from `photoId` of a product or from the list of the extra photos |

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductPhotoController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    B->>C: GET /api/product-photos/7c0f...
    C->>S: getPhoto(photoId)
    S->>D: Read the photo
    alt No such photo
        S-->>B: 404 NOT_FOUND
    end
    S-->>C: The JPEG file
    C-->>B: 200 with the picture
```

## Answer

`200 OK` with the bytes of a JPEG file (`Content-Type: image/jpeg`) and no JSON. The header
`Cache-Control: max-age=31536000, public, immutable` tells the browser to keep it for a year.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no such photo, or an admin replaced or removed it. `ProductPicture` shows a drawing then |

## Read the code

1. [ProductPhotoController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductPhotoController.java) `get`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `getPhoto`
3. [ProductPhoto](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/ProductPhoto.java)
