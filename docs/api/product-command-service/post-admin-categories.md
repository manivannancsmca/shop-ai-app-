# Add a new category

`POST /api/admin/categories`

Saves a new category. The admin can choose it for a product at once. Customers see it when it has a product for sale,
see [GET /api/categories](get-categories.md).

| | |
|---|---|
| Who can call it | An admin |
| Called from | [CategoryForm.jsx](../../../frontend/src/features/admin/CategoryForm.jsx), with `useAdminChange` in [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `name` | Required, up to 50 characters. Spaces at the start and at the end do not count |

```json
{ "name": "Garden" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as CategoryController
    participant S as CategoryService
    participant D as MySQL (product_command)
    B->>C: POST /api/admin/categories
    C->>S: create(name)
    S->>S: Remove spaces that nobody needs
    S->>D: Is there a category with this name? "bakery" is the same as "Bakery"
    alt The name is there
        S-->>B: 409 CATEGORY_ALREADY_EXISTS
    end
    S->>D: Save the category
    S-->>C: Category
    C-->>B: 201 with the category
```

There is no Kafka event. The other services get the name with the product events.

## Answer

`201 Created`:

```json
{ "id": 35, "name": "Garden", "products": 0 }
```

## Errors

| Status | Code | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | The name is empty or too long. `errors.name` has the text for the form |
| 409 | `CATEGORY_ALREADY_EXISTS` | There is a category with this name |

## Read the code

1. [CategoryController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/CategoryController.java) `create`
2. [SaveCategoryRequest](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/SaveCategoryRequest.java)
3. [CategoryService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/CategoryService.java) `create`, `checkIsFree`, `clean`
