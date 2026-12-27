# List all categories for the admin

`GET /api/admin/categories`

Gives every category with its id, its name and the number of its products. The admin page **Categories** shows them, and the
forms of the admin use them.

| | |
|---|---|
| Who can call it | An admin |
| Called from | `useCategories` in [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js), for [AdminCategoriesPage.jsx](../../../frontend/src/features/admin/AdminCategoriesPage.jsx), [DetailsFields.jsx](../../../frontend/src/features/admin/DetailsFields.jsx) and [NewCoupon.jsx](../../../frontend/src/features/admin/NewCoupon.jsx). Also [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) |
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
    participant S as CategoryService
    participant D as MySQL (product_command)
    B->>C: GET /api/admin/categories
    C->>S: listWithCount()
    S->>D: Read all categories, sorted by name, and count their products
    S-->>C: Categories
    C-->>B: 200 with the list
```

## Answer

`200 OK`, sorted by name:

```json
[
  { "id": 9, "name": "Bakery", "products": 2 },
  { "id": 13, "name": "Beverages", "products": 0 }
]
```

`products` counts drafts and retired products too. With 0, the admin can
[change the name](put-admin-categories-id.md).

No special errors.

## Read the code

1. [CategoryController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/CategoryController.java) `list`
2. [CategoryService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/CategoryService.java) `listWithCount`
3. [CategoryRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/CategoryRepository.java) `findAllWithCount`
4. [CategoryResponse](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/CategoryResponse.java) `from`
