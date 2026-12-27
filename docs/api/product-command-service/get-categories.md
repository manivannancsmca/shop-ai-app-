# List the categories for customers

`GET /api/categories`

Gives the names of the categories with at least one product for sale. The website adds the ones that it does not know to
its own list, so customers see the categories that an admin added.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | `useCategoryNames` in [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js), for [CategoriesPage.jsx](../../../frontend/src/features/catalogue/CategoriesPage.jsx), [SearchPage.jsx](../../../frontend/src/features/catalogue/SearchPage.jsx) and [SearchFilters.jsx](../../../frontend/src/features/catalogue/SearchFilters.jsx) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CategoryController
    participant S as CategoryService
    participant D as MySQL (product_command)
    B->>C: GET /api/categories
    C->>S: listForCustomers()
    S->>D: Read the categories of all PUBLISHED products, each name once
    S-->>C: Names
    C-->>B: 200 with the list
```

The browser asks again after 5 minutes. If there is no answer, the website shows its own list of 28 categories.

## Answer

`200 OK`, sorted by name:

```json
["Bakery", "Dairy & Eggs", "Garden"]
```

No special errors.

## Read the code

1. [CategoryController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/CategoryController.java) `listForCustomers`
2. [CategoryService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/CategoryService.java) `listForCustomers`
3. [CategoryRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/CategoryRepository.java) `findNamesForCustomers`
4. [categories.js](../../../frontend/src/features/catalogue/categories.js) `addNewCategories`
