# Give the newest price to another service

`GET /internal/products`

`order-service` asks here for the price and the name, because MySQL always has the newest ones. The copy in Elasticsearch
can be a few seconds old.

| | |
|---|---|
| Who can call it | Only our own services, with the role `SERVICE` |
| Called from | [HttpProductClient](../../../services/order-service/src/main/java/com/shop/order/infrastructure/HttpProductClient.java) of `order-service`, for [POST /api/quotes](../order-service/post-quotes.md) and [POST /api/coupons/{code}/preview](../order-service/post-coupons-code-preview.md) |
| Service | `product-command-service` (8101), MySQL |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `?ids=` | Required, 1 to 100 ids, for example `?ids=16&ids=21` or `?ids=16,21` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant O as order-service
    participant C as InternalProductController
    participant S as ProductCommandService
    participant D as MySQL (product_command)
    O->>C: GET /internal/products?ids=16&ids=21
    C->>S: getPublishedProducts(ids)
    S->>D: Read the products with these ids and the status PUBLISHED
    S-->>C: Products
    C-->>O: 200 with the products
```

If this service does not answer, `order-service` answers `503` to its own caller. Nobody gets an old price.

## Answer

`200 OK`. A product that is not for sale is missing. Here product 21 is still a draft:

```json
[
  {
    "id": 16,
    "sku": "CHIPS-1",
    "name": "Potato Chips",
    "category": "Snacks & Chocolates",
    "price": 50.0000,
    "currency": "INR"
  }
]
```

No special errors. The caller must check itself if a product is missing.

## Read the code

1. [InternalProductController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/InternalProductController.java) `getPublished`
2. [ProductCommandService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductCommandService.java) `getPublishedProducts`
3. [QuoteService](../../../services/order-service/src/main/java/com/shop/order/application/QuoteService.java) `createQuote`, `previewCoupon` in `order-service`
