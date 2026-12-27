# List products that go well with a product

`GET /api/product-matches`

Gives the products for "Goes well with" on the product page. An admin chose them. Only products that are for sale are in
the answer.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | `useMatches` in [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js), for [ProductPage.jsx](../../../frontend/src/features/catalogue/ProductPage.jsx). `commerce-mcp-server` calls it directly for the tool [find_matching_products](../commerce-mcp-server/post-mcp-find-matching-products.md), in [HttpProductClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpProductClient.java) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`). None for `commerce-mcp-server`, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?productId=` | Required. The id of the product |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser or commerce-mcp-server
    participant C as ProductMatchController
    participant S as ProductMatchService
    participant D as MySQL (product_command)
    B->>C: GET /api/product-matches?productId=16
    C->>S: getPublishedMatches(product)
    S->>D: Read the product
    alt No such product, or it is not PUBLISHED
        S-->>B: 200 with an empty list
    end
    S->>D: Read the pairs with this product, and the other products
    S->>S: Sort them by name, and keep only the published ones
    S-->>C: Products
    C-->>B: 200 with the products
```

The stock is not in the answer. The product page and `commerce-mcp-server` ask `inventory-service` for it.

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
    "status": "PUBLISHED",
    "attributes": { "Pack": "200 g" },
    "photoId": null,
    "version": 2
  }
]
```

No special errors. A product that does not exist gives an empty list and not 404.

## Read the code

1. [ProductMatchController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductMatchController.java) `listForCustomers`
2. [ProductMatchService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductMatchService.java) `getPublishedMatches`, `getMatches`
3. [ProductMatchRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductMatchRepository.java) `findByProduct`
