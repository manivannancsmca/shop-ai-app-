# List and search the products for the admin

`GET /api/admin/products`

One page of all products, also drafts and products that we no longer sell. The search reads MySQL and not Elasticsearch.
If nothing has the words, it looks for a typing mistake and searches again.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [AdminProductsPage.jsx](../../../frontend/src/features/admin/AdminProductsPage.jsx), [AdminSearchPage.jsx](../../../frontend/src/features/admin/AdminSearchPage.jsx), [useAdminSuggestions.js](../../../frontend/src/features/admin/useAdminSuggestions.js), [MatchBox.jsx](../../../frontend/src/features/admin/MatchBox.jsx), the admin chat ([ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx), [SearchAnswer.jsx](../../../frontend/src/features/admin/ask/SearchAnswer.jsx)), [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?q=` | Up to 200 characters, default empty. Every word must be in the name, SKU, brand or category. A part of a word is enough |
| Address | `?status=` | `DRAFT`, `PUBLISHED` or `RETIRED`. Without it: all |
| Address | `?minPrice=`, `?maxPrice=` | 0 or more, at most 2 digits after the point. Both prices are included |
| Address | `?sort=` | `name`, `category.name`, `price` or `status`. Another word gives 400. Without it: the newest product first |
| Address | `?desc=` | `true` turns the order around. Default `false`. It works only together with `sort` |
| Address | `?page=` | 0 or more, default 0 |
| Address | `?size=` | 1 to 100, default 20 |

`from` and `to` (days) are possible in the address like in the other lists, but they do nothing here.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductCommandController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    B->>C: GET /api/admin/products?q=tomatto
    C->>S: listProducts(text, status, prices, options, page, size)
    S->>D: Read one page with these filters, and count all
    opt Nothing found
        S->>D: Which of the words are in a product?
        opt At least one word is in no product
            S->>D: Read the names, brands and categories of all products
            S->>S: Take the closest word for each wrong word
        end
        S->>D: Search again with these words
    end
    S-->>C: The page, and the corrected words
    C-->>B: 200 with the products
```

## Answer

`200 OK`:

```json
{
  "products": [
    {
      "id": 22,
      "sku": "TOM-1",
      "name": "Fresh Tomatoes",
      "description": "Red and ripe.",
      "brand": "Test Brand",
      "categoryId": 7,
      "category": "Fruits & Vegetables",
      "price": 40.0000,
      "currency": "INR",
      "status": "PUBLISHED",
      "attributes": { "Pack": "1 kg" },
      "photoId": null,
      "version": 1
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "correctedText": "tomatoes"
}
```

`correctedText` has the words that we searched for instead. It is `null` if there was no typing mistake, or if the second
search found nothing too.

No special errors.

## Read the code

1. [ProductCommandController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductCommandController.java) `list`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `listProducts`, `correctTypingMistakes`
3. [ProductFilter](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductFilter.java) `of`, `ofPrice`
4. [ClosestWord](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ClosestWord.java) `find`
5. [ListOptions](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ListOptions.java) `toSort`
