# Get the brands for the filter

`GET /api/search/brands`

The names for the brand filter next to the search results. They come from all products of the search, not only from the
page that the customer sees.

| | |
|---|---|
| Who can call it | Everybody. The service itself has no login check |
| Called from | [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js) |
| Service | `product-query-service` (8102), Elasticsearch |
| Limit | 120 calls per minute (route `products`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `q` | Optional, up to 500 characters. The words of the customer |
| Address | `category` | Optional. The exact name of a category |

The other filters (price, stars and so on) do not change this list.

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
    B->>C: GET /api/search/brands?q=chips
    C->>S: findBrands(q, category)
    alt Elasticsearch works
        S->>E: The same search as for the products, and count the brands
    else It is down, or it gave an error in the last 30 seconds
        S->>P: GET /api/published-products, at most 100 products
        S->>S: Take the brands of these products
    end
    S-->>C: Brands
    C-->>B: 200 with the names
```

The search is the one from [GET /api/search/products](get-search-products.md). So for a longer question it also asks the AI
model for the meaning.

## Answer

`200 OK`, sorted by name, at most 100 brands. Nothing found gives an empty list:

```json
["Crumble Co", "Happy Bites"]
```

No special errors.

## Read the code

1. [ProductQueryController](../../../services/product-query-service/src/main/java/com/shop/productquery/api/ProductQueryController.java) `findBrands`
2. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `findBrands`, `searchOrBackup`
3. [ProductSearchService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/ProductSearchService.java) `findBrands`, `find`
4. [HttpBackupProductClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpBackupProductClient.java) `find`
