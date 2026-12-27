# Show one product to the admin

`GET /api/admin/products/{id}`

Gives one product with every status, also a draft. It comes from MySQL, so it is always the newest one.
Customers use [GET /api/products/{id}](../product-query-service/get-products-id.md), which reads Elasticsearch.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useAdminProduct`), for the page [EditProduct.jsx](../../../frontend/src/features/admin/EditProduct.jsx) |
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
    participant C as ProductCommandController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    B->>C: GET /api/admin/products/16
    C->>S: getProduct(id)
    S->>D: Read the product with its category and specifications
    alt No such product
        S-->>B: 404 NOT_FOUND
    end
    S-->>C: Product
    C-->>B: 200 with the product
```

## Answer

`200 OK`. The page keeps the `version` and sends it back with every change.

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

The `status` is `DRAFT`, `PUBLISHED` or `RETIRED`. MySQL keeps 4 digits after the point, so the price has them too.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `get`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `getProduct`
3. [ProductResponse](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductResponse.java) `from`
