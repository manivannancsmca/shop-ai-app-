# See one product

`GET /api/products/{id}`

Gives one product to the product page. It comes from Elasticsearch. If Elasticsearch is down, it comes from MySQL, and
the customer does not notice it.

| | |
|---|---|
| Who can call it | Everybody. The service itself has no login check |
| Called from | [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js), [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (looks if a change has arrived in the search) |
| Service | `product-query-service` (8102), Elasticsearch |
| Limit | 120 calls per minute (route `products`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the product, a number |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductQueryController
    participant S as CatalogueService
    participant E as Elasticsearch
    participant P as product-command-service (MySQL)
    B->>C: GET /api/products/16
    C->>S: getProduct(16)
    alt Elasticsearch works
        S->>E: Read the product, only with the status PUBLISHED
    else It is down, or it gave an error in the last 30 seconds
        S->>P: GET /api/published-products/16
    end
    alt No such product
        S-->>B: 404 NOT_FOUND
    end
    S-->>C: Product
    C-->>B: 200 with the product
```

After an error, we do not ask Elasticsearch for 30 seconds. So not every customer has to wait for the same error.
If `product-command-service` is down too, the answer is `500`.

## Answer

`200 OK`:

```json
{
  "id": 16,
  "sku": "CHIPS-1",
  "name": "Potato Chips",
  "description": "Thin and crunchy potato chips with salt.",
  "brand": "Happy Bites",
  "category": "Snacks & Chocolates",
  "price": 50.0,
  "currency": "INR",
  "attributes": { "Pack": "90 g" },
  "photoId": null,
  "version": 1
}
```

The stock and the stars are not here, they have their own APIs. `version` is for the admin pages: they compare it
with the version in MySQL.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The product does not exist, or it is not in the shop (not published yet, or retired) |

A new product is here only some seconds after an admin published it. The event has to arrive first, see
[Events](../events.md).

## Read the code

1. [ProductQueryController](../../../services/product-query-service/src/main/java/com/shop/productquery/api/ProductQueryController.java) `getProduct`
2. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `getProduct`, `searchOrBackup`
3. [ProductSearchService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/ProductSearchService.java) `getProduct`
4. [HttpBackupProductClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpBackupProductClient.java) `get`
5. [ProductIndexService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/ProductIndexService.java) `apply` keeps the copy up to date
