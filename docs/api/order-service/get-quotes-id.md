# Show an offer

`GET /api/quotes/{id}`

Gives an offer (a *quote*) again. The chat needs it: when the AI prepared an order, the website reads the products and
the price here, and not from the text of the AI.

| | |
|---|---|
| Who can call it | A customer, with the token of the browser. An AI application cannot call it |
| Called from | [PreparedOrder.jsx](../../../frontend/src/features/orders/PreparedOrder.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The `quoteId` from [POST /api/quotes](post-quotes.md) |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as QuoteController
    participant Q as QuoteService
    participant D as MySQL (orders)
    B->>C: GET /api/quotes/5b0c1f0e...
    C->>Q: getQuote(customer, id)
    Q->>D: Read the quote with this id and this customer
    alt No such quote
        Q-->>B: 404 NOT_FOUND
    end
    Q->>D: Read its products
    Q-->>C: Quote
    C-->>B: 200 with the quote
```

An old quote is still in the answer, there is no error for it. Look at `expiresAt`. Only
[POST /api/orders](post-orders.md) refuses it.

## Answer

`200 OK`:

```json
{
  "quoteId": "5b0c1f0e-6a55-4c1b-9d0e-2f6f2a1f7c11",
  "items": [
    { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 2, "couponApplies": false }
  ],
  "address": { "fullName": "Test Customer", "mobile": "9000000000", "street": "1 Test Street", "city": "Chennai", "pinCode": "600001" },
  "deliveryTime": null,
  "couponCode": null,
  "discount": 0.00,
  "total": 100.00,
  "currency": "INR",
  "expiresAt": "2026-12-27T12:45:00Z"
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The quote does not exist, or it belongs to somebody else |

## Read the code

1. [QuoteController](../../../services/order-service/src/main/java/com/shop/order/api/QuoteController.java) `get`
2. [QuoteService](../../../services/order-service/src/main/java/com/shop/order/application/QuoteService.java) `getQuote`
3. [QuoteRepository](../../../services/order-service/src/main/java/com/shop/order/application/QuoteRepository.java) `findByIdAndCustomerId`
4. [SecurityConfig](../../../services/order-service/src/main/java/com/shop/order/infrastructure/SecurityConfig.java) `fromBrowser`: why an AI application cannot call it
