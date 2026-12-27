# Find the photos that some products have now

`GET /api/product-photos`

Gives the id of the main photo for up to 100 products. The order pages need it, because an order does not save the photo:
the old photo is deleted when an admin changes it.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | `usePhotoIds` in [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js), for [OrdersPage.jsx](../../../frontend/src/features/orders/OrdersPage.jsx), [OrderPage.jsx](../../../frontend/src/features/orders/OrderPage.jsx) and [OrderParts.jsx](../../../frontend/src/features/orders/OrderParts.jsx) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 600 calls per minute, at most 300 at once (route `product-photos`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?productIds=` | Required, 1 to 100 ids, for example `16,21` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductPhotoController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    B->>C: GET /api/product-photos?productIds=16,21
    C->>S: getProductsWithPhoto(ids)
    S->>D: Read these products, but no drafts and only with a photo
    S-->>C: Products
    C-->>B: 200 with the photo ids
```

Products that we no longer sell are in the answer too, because old orders show them.

## Answer

`200 OK`. Product 21 is missing here, because it has no photo.

```json
[
  { "productId": 16, "photoId": "7c0f7f0e-1f5b-4a55-8d3c-0a4e5b6c7d8e" }
]
```

No special errors.

## Read the code

1. [ProductPhotoController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductPhotoController.java) `findPhotoIds`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `getProductsWithPhoto`
3. [PhotoIdResponse](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/PhotoIdResponse.java) `from`
