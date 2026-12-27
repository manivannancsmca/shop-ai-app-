# Change the details of a product

`PUT /api/admin/products/{id}`

Changes the name, the description, the brand, the category and the specifications. The price, the photo and the status
have their own addresses. The SKU cannot change.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [EditProduct.jsx](../../../frontend/src/features/admin/EditProduct.jsx) (`DetailsForm`), with `useProductChange` in [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Body | `version` | Required. The version that the admin saw on the screen |
| Body | `name` | Required, up to 200 characters |
| Body | `description` | Required, up to 2000 characters |
| Body | `brand` | Required, up to 100 characters |
| Body | `categoryId` | Required. The ids come from [GET /api/admin/categories](get-admin-categories.md) |
| Body | `attributes` | Required, but it can be empty (`{}`). Name up to 100 characters, value up to 500, both not empty |

Send all fields, also the ones that stay the same. The new `attributes` replace all old ones.

```json
{
  "version": 3,
  "name": "Potato Chips Classic",
  "description": "Thin and crispy, with a little salt.",
  "brand": "Test Brand",
  "categoryId": 12,
  "attributes": { "Pack": "150 g" }
}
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
    B->>C: PUT /api/admin/products/16
    C->>S: changeDetails(id, version, ...)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The version is not the same
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Read the category
    alt No such category
        S-->>B: 404 NOT_FOUND
    else The product is retired
        S-->>B: 409 PRODUCT_RETIRED
    end
    S->>D: Save the product
    opt Customers can see the product (PUBLISHED)
        S->>D: Save the event ProductUpdated
    end
    S->>D: Copy the new name to the reviews of this product, for the search of the admin
    Note over S,D: All of this is one transaction
    S-->>C: Product
    C-->>B: 200 with the product
```

## Answer

`200 OK` with the whole product and its new `version`:

```json
{
  "id": 16,
  "sku": "CHIPS-1",
  "name": "Potato Chips Classic",
  "description": "Thin and crispy, with a little salt.",
  "brand": "Test Brand",
  "categoryId": 12,
  "category": "Snacks & Chocolates",
  "price": 50.0000,
  "currency": "INR",
  "status": "PUBLISHED",
  "attributes": { "Pack": "150 g" },
  "photoId": null,
  "version": 4
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product or the category does not exist |
| 409 | `STALE_VERSION` | Somebody else changed the product after this admin opened it. Load it again |
| 409 | `PRODUCT_RETIRED` | We no longer sell the product, so nobody can change it |

## After the answer

Only for a published product: the event `ProductUpdated` brings the new data to the search, the cart and the stock list.
This takes a few seconds. See [Events](../events.md).

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `changeDetails`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `changeDetails`, `findProductForChange`, `saveAndTellOthers`
3. [Product](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Product.java) `changeDetails`, `checkNotRetired`
4. [ProductEventService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductEventService.java) `saveEvent`
5. [ReviewRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ReviewRepository.java) `changeProductText`
