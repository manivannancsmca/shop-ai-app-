# Get suggestions for the search box

`GET /api/search/suggestions`

Product names, categories and brands, while the customer is typing. Suggestions are only a small help, so without
Elasticsearch the list is empty and there is no error.

| | |
|---|---|
| Who can call it | Everybody. The service itself has no login check |
| Called from | [catalogueHooks.js](../../../frontend/src/features/catalogue/catalogueHooks.js), from 2 letters on |
| Service | `product-query-service` (8102), Elasticsearch |
| Limit | 120 calls per minute (route `suggestions`). It is its own limit, so somebody who types a lot can still open products |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `q` | Required, up to 100 characters. With only spaces, the list is empty |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductQueryController
    participant S as CatalogueService
    participant G as SuggestionService
    participant E as Elasticsearch
    B->>C: GET /api/search/suggestions?q=ban
    C->>S: suggest(q)
    alt Elasticsearch is down, or it gave an error in the last 30 seconds
        S-->>B: 200 with an empty list
    end
    S->>G: suggest(q)
    G->>E: Names, categories and brands with exactly these letters (three questions in one call)
    opt Nothing found
        G->>E: The same, but typing mistakes are allowed
    end
    G-->>C: Suggestions
    C-->>B: 200 with the list
```

We allow mistakes only if nothing has the exact letters. So a correct word never gets wrong suggestions.

## Answer

`200 OK`. At most 6 products, then 2 categories, then 2 brands, and only from published products:

```json
[
  { "type": "PRODUCT", "text": "Fresh Bananas", "corrected": false }
]
```

`type` is `PRODUCT`, `CATEGORY` or `BRAND`. `corrected` is `true` if this is only the closest word for a typing mistake.

No special errors.

## Read the code

1. [ProductQueryController](../../../services/product-query-service/src/main/java/com/shop/productquery/api/ProductQueryController.java) `suggest`
2. [CatalogueService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/CatalogueService.java) `suggest`, `searchOrBackup`
3. [SuggestionService](../../../services/product-query-service/src/main/java/com/shop/productquery/application/SuggestionService.java) `suggest`, `startsWith`, `startsNearlyWith`, `find`
