# Publish a product

`POST /api/admin/products/{id}/publish`

Makes a draft visible for customers: `DRAFT` becomes `PUBLISHED`. There is no way back to a draft. An admin can only
stop selling the product, see [POST /api/admin/products/{id}/retire](post-admin-products-id-retire.md).

| | |
|---|---|
| Who can call it | An admin |
| Called from | [EditProduct.jsx](../../../frontend/src/features/admin/EditProduct.jsx) (`StatusBox`), [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) (fills a new shop) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product |
| Body | `version` | Required. The version that the admin saw on the screen |

```json
{ "version": 0 }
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
    B->>C: POST /api/admin/products/16/publish
    C->>S: publish(id, version)
    S->>D: Read the product
    alt No such product
        S-->>B: 404 NOT_FOUND
    else The version is not the same
        S-->>B: 409 STALE_VERSION
    else The product is not a draft
        S-->>B: 409 PRODUCT_NOT_DRAFT
    end
    S->>D: Save the status PUBLISHED and the event ProductPublished, in one transaction
    S-->>C: Product
    C-->>B: 200 with the product
```

## Answer

`200 OK` with the whole product and its new `version`:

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
  "photoId": null,
  "version": 1
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist |
| 409 | `STALE_VERSION` | Somebody else changed the product after this admin opened it. Load it again |
| 409 | `PRODUCT_NOT_DRAFT` | The product is already published or retired |

## After the answer

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant P as product-command-service
    participant K as Kafka
    participant Q as product-query-service
    participant C as cart-service
    participant I as inventory-service
    P->>K: ProductPublished
    par
        K->>Q: Save the product in Elasticsearch. The search finds it now
    and
        K->>C: Save a copy. Customers can put it into the cart now
    and
        K->>I: Make a row for the stock. An admin must add the stock
    end
```

This takes a few seconds. The admin page asks every 2 seconds if the product is in the search
(`useIsInSearch` in [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js)). See [Events](../events.md).

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `publish`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `publish`, `findProductForChange`, `saveAndTellOthers`
3. [Product](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/Product.java) `publish`
4. [ProductEventService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductEventService.java) `saveEvent`
5. [StockService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockService.java) `saveProduct` in `inventory-service`
