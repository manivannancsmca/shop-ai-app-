# Add a new product

`POST /api/admin/products`

Saves a new product as a draft (`DRAFT`). Customers cannot see a draft. They see it after
[POST /api/admin/products/{id}/publish](post-admin-products-id-publish.md).

| | |
|---|---|
| Who can call it | An admin |
| Called from | [NewProduct.jsx](../../../frontend/src/features/admin/NewProduct.jsx), [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) (fills a new shop) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `sku` | Required, up to 50 characters. The product number. It is unique and cannot change later |
| Body | `name` | Required, up to 200 characters |
| Body | `description` | Required, up to 2000 characters |
| Body | `brand` | Required, up to 100 characters |
| Body | `categoryId` | Required. The ids come from [GET /api/admin/categories](get-admin-categories.md) |
| Body | `price` | Required, more than 0, at most 2 digits after the point. The currency is always `INR` |
| Body | `attributes` | Required, but it can be empty (`{}`). Name up to 100 characters, value up to 500, both not empty |

```json
{
  "sku": "CHIPS-1",
  "name": "Potato Chips",
  "description": "Thin and crispy, with a little salt.",
  "brand": "Test Brand",
  "categoryId": 12,
  "price": 50.00,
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
    B->>C: POST /api/admin/products
    C->>S: createProduct(sku, name, ...)
    S->>D: Is there already a product with this SKU?
    alt Yes
        S-->>B: 409 SKU_ALREADY_EXISTS
    end
    S->>D: Read the category
    alt No such category
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Save the product as DRAFT
    S-->>C: Product
    C-->>B: 201 Created with the product
```

There is no event, because nobody else may know about a draft.

## Answer

`201 Created` with the new product. The next change needs the `version`.

```json
{
  "id": 16,
  "sku": "CHIPS-1",
  "name": "Potato Chips",
  "description": "Thin and crispy, with a little salt.",
  "brand": "Test Brand",
  "categoryId": 12,
  "category": "Snacks & Chocolates",
  "price": 50.00,
  "currency": "INR",
  "status": "DRAFT",
  "attributes": { "Pack": "150 g" },
  "photoId": null,
  "version": 0
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The category does not exist |
| 409 | `SKU_ALREADY_EXISTS` | Another product has this SKU |
| 409 | `DATA_CONFLICT` | The database refused it, for example because two calls saved the same SKU at the same moment |

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `create`
2. [CreateProductRequest](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/CreateProductRequest.java) with the rules for the fields
3. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `createProduct`
4. [Product](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Product.java): a new product always starts as a draft
