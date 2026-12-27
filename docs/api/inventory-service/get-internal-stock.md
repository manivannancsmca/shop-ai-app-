# Tell order-service how many pieces are free

`GET /internal/stock`

`order-service` asks for the real stock before it makes an offer (a *quote*). This only reads the numbers. The pieces are
reserved later, when the customer orders.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role `SERVICE` |
| Called from | `order-service` in [HttpStockClient](../../../services/order-service/src/main/java/com/shop/order/infrastructure/HttpStockClient.java), for [POST /api/quotes](../order-service/post-quotes.md) |
| Service | `inventory-service` (8104), MySQL |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Header | `Authorization` | `Bearer` and the token of the service |
| Address | `productIds` | Required, 1 to 100 ids, for example `?productIds=16&productIds=21` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant O as order-service
    participant C as StockInternalController
    participant S as StockService
    participant D as MySQL (stock_items)
    O->>C: GET /internal/stock?productIds=16&productIds=21
    C->>S: getStock(ids)
    S->>D: Read the rows of these products
    S-->>C: Stock items
    C-->>O: 200 with the list
    O->>O: Compare with the quantities of the customer
```

How `order-service` gets its token is in [every-request.md](../every-request.md).

## Answer

`200 OK`. The numbers are the real ones, not at most 10 as in [GET /api/stock](get-stock.md). A product without a stock
row is missing, and `order-service` counts it as 0.

```json
[
  { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "available": 25, "reserved": 2, "sold": true },
  { "productId": 21, "sku": "TEA-1", "name": "Green Tea", "available": 3, "reserved": 0, "sold": true }
]
```

`order-service` reads only `productId` and `available`.

No special errors. If this call takes longer than 2 seconds, `order-service` answers its own caller with
`503 SERVICE_UNAVAILABLE`.

## Read the code

1. [StockInternalController](../../../services/inventory-service/src/main/java/com/shop/inventory/api/StockInternalController.java) `getStock`
2. [StockService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockService.java) `getStock`
3. [QuoteService](../../../services/order-service/src/main/java/com/shop/order/application/QuoteService.java) `createQuote` in `order-service`
