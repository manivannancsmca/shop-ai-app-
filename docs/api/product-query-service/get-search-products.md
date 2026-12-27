# Search products

`GET /api/search/products`

The product search and the product list of the shop, with all filters. It finds products by words, and for longer
questions also by meaning. If Elasticsearch is down, there is a simple list from MySQL.

| | |
|---|---|
| Who can call it | Everybody. The service itself has no login check |
| Called from | [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js), and [HttpProductClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpProductClient.java) of `commerce-mcp-server` for Ask Kadai (directly, not through the gateway) |
| Service | `product-query-service` (8102), Elasticsearch |
| Limit | 120 calls per minute (route `products`) |

## Request

Everything is optional, and everything is a parameter in the address.

| Where | Name | Rule |
|---|---|---|
| Address | `q` | The words of the customer, up to 500 characters. Without it, all products |
| Address | `category` | The exact name of a category |
| Address | `brand` | The exact name of a brand. It can be there several times: `brand=Amul&brand=Nestle` |
| Address | `minPrice`, `maxPrice` | 0 to 1000000000 |
| Address | `minRating` | 1 to 5. Only products with at least so many stars |
| Address | `inStock` | `true`: only products that a customer can buy now. Default `false` |
| Address | `onlyNew` | `true`: only the 50 newest products of the shop. Default `false` |
| Address | `sort` | `BEST_MATCH` (default), `PRICE_LOW_TO_HIGH`, `PRICE_HIGH_TO_LOW`, `NEWEST_FIRST` or `BEST_RATED` |
| Address | `page` | 0 to 99. Default 0 |
| Address | `size` | 1 to 100. Default 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductQueryController
    participant S as CatalogueService
    participant E as Elasticsearch
    participant O as Ollama (AI model)
    participant P as product-command-service (MySQL)
    participant I as inventory-service
    B->>C: GET /api/search/products?q=chips
    C->>S: findAllowedProducts, then search
    opt With minRating
        S->>P: GET /api/reviews/rated-products
    end
    opt inStock=true
        S->>I: GET /api/stock/available-products
    end
    opt sort=BEST_RATED
        S->>P: GET /api/reviews/all-ratings
    end
    alt One of these two services does not answer
        S-->>B: 503 SERVICE_UNAVAILABLE
    end
    alt Elasticsearch works
        S->>E: Search by words, with all filters
        opt Nothing found, or 3 words and more
            S->>O: Make a vector of the question (its meaning)
            S->>E: Search by words and by meaning together
        end
    else It is down, or it gave an error in the last 30 seconds
        S->>P: GET /api/published-products, at most 100 products
        S->>S: Filter, sort and cut the page here
    end
    C-->>B: 200 with one page of products
```

Good to know:

- Small typing mistakes are fine: "choclate" finds chocolate.
- If Ollama does not answer, the search by words still works. We ask Ollama again after 30 seconds.
- If Elasticsearch only refuses one bad search (`400`), this search uses MySQL. The next one asks Elasticsearch again.
- If Elasticsearch and `product-command-service` are both down, the answer is `500`.

## Answer

`200 OK`. `total` counts all products of the search, not only this page:

```json
{
  "products": [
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
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "onlySimilar": false,
  "limited": false
}
```

- `onlySimilar` is `true` if no product has the words of the customer. Then these products are only close to the meaning.
- `limited` is `true` if this is the simple list from MySQL. The website tells the customer both.

| Status | Code | When |
|---|---|---|
| 503 | `SERVICE_UNAVAILABLE` | The filter for stars or stock, or the order `BEST_RATED`, needs a service that does not answer. The text tells the customer what to change |

A wrong parameter gives `400` without a code.

## Read the code

1. [ProductQueryController](../../../services/product-query-service/src/main/java/com/shop/productquery/api/ProductQueryController.java) `search`
2. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `findAllowedProducts`, `search`, `searchOrBackup`, `searchBackup`
3. [ProductSearchService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/ProductSearchService.java) `search`, `byWords`, `createFilters`, `isQuestion`
4. [TextEmbedder](../../../services/product-query-service/src/main/java/com/shop/productquery/application/TextEmbedder.java) `embedQuestion`
5. [HttpBackupProductClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpBackupProductClient.java) `find`, `findRatedProducts`, `getAllRatings`
6. [HttpStockClient](../../../services/product-query-service/src/main/java/com/shop/productquery/infrastructure/HttpStockClient.java) `findProductsInStock`
