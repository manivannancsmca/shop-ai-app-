# Change the name of a category

`PUT /api/admin/categories/{id}`

Gives a category another name, for example after a typing mistake. It works only while the category has no products:
the search, the coupons and the links know a category by its name.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [CategoryForm.jsx](../../../frontend/src/features/admin/CategoryForm.jsx), with `useAdminChange` in [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the category |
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
    B->>C: PUT /api/admin/categories/35
    C->>S: rename(id, name)
    S->>D: Read the category
    alt No such category
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Has it a product? Drafts and retired ones count too
    alt It has products
        S-->>B: 409 CATEGORY_HAS_PRODUCTS
    end
    S->>D: Is there another category with the new name?
    alt The name is there
        S-->>B: 409 CATEGORY_ALREADY_EXISTS
    end
    S->>D: Save the new name
    S-->>C: Category
    C-->>B: 200 with the category
```

A coupon that somebody made for this empty category keeps the old name, so it does not work any more.

## Answer

`200 OK`:

```json
{ "id": 35, "name": "Garden", "products": 0 }
```

## Errors

| Status | Code | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | The name is empty or too long. `errors.name` has the text for the form |
| 404 | `NOT_FOUND` | The category does not exist |
| 409 | `CATEGORY_HAS_PRODUCTS` | The category has products, so its name must stay |
| 409 | `CATEGORY_ALREADY_EXISTS` | Another category has this name |

## Read the code

1. [CategoryController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/CategoryController.java) `rename`
2. [CategoryService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/CategoryService.java) `rename`, `checkIsFree`
3. [Category](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Category.java) `rename`
