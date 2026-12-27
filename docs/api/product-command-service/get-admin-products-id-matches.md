# List the matches of a product for the admin

`GET /api/admin/products/{id}/matches`

Gives all products that an admin connected with this one ("Goes well with"). Also drafts and products that we no longer
sell are in the list, so the admin can remove them. Customers use [GET /api/product-matches](get-product-matches.md).

| | |
|---|---|
| Who can call it | An admin |
| Called from | [MatchBox.jsx](../../../frontend/src/features/admin/MatchBox.jsx), [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) |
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
    participant C as ProductMatchController
    participant S as ProductMatchService
    participant D as MySQL (product_command)
    B->>C: GET /api/admin/products/16/matches
    C->>S: getMatches(product)
    S->>D: Is there such a product?
    alt No
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Read the pairs with this product, and the other products
    S-->>C: Products, sorted by name
    C-->>B: 200 with the products
```

A pair is saved only once and counts for both products. So this product can be on both sides of a pair.

## Answer

`200 OK`, sorted by name:

```json
[
  {
    "id": 21,
    "sku": "DIP-1",
    "name": "Tomato Dip",
    "description": "A mild dip for chips.",
    "brand": "Test Brand",
    "categoryId": 21,
    "category": "Sauces & Spreads",
    "price": 80.0000,
    "currency": "INR",
    "status": "DRAFT",
    "attributes": { "Pack": "200 g" },
    "photoId": null,
    "version": 2
  }
]
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |

## Read the code

1. [ProductMatchController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductMatchController.java) `list`
2. [ProductMatchService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductMatchService.java) `getMatches`
3. [ProductMatch](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/ProductMatch.java) `getOther`
