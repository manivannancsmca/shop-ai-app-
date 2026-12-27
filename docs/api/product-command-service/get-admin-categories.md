# List all categories for the admin

`GET /api/admin/categories`

Gives the id and the name of every category, for the forms of the admin. No API can add or change a category: the
database migrations of the service do it.

| | |
|---|---|
| Who can call it | An admin |
| Called from | `useCategories` in [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js), for [DetailsFields.jsx](../../../frontend/src/features/admin/DetailsFields.jsx) and [NewCoupon.jsx](../../../frontend/src/features/admin/NewCoupon.jsx). Also [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CategoryController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    B->>C: GET /api/admin/categories
    C->>S: listCategories()
    S->>D: Read all categories, sorted by name
    S-->>C: Categories
    C-->>B: 200 with the list
```

## Answer

`200 OK`, sorted by name:

```json
[
  { "id": 9, "name": "Bakery" },
  { "id": 13, "name": "Beverages" }
]
```

No special errors.

## Read the code

1. [CategoryController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/CategoryController.java) `list`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `listCategories`
3. [CategoryResponse](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/CategoryResponse.java) `from`
4. [V12__add_more_categories.sql](../../../services/product-command-service/src/main/resources/db/migration/V12__add_more_categories.sql): how new categories come in
