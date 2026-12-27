# Get an offer with the real price

`POST /api/quotes`

Checks the price and the stock of some products and saves an offer (a *quote*). The customer can order for exactly this
price for 15 minutes, with [POST /api/orders](post-orders.md). It does not place an order and reserves no stock.

| | |
|---|---|
| Who can call it | A customer. An AI application can do it too, with a token that `commerce-mcp-server` exchanged |
| Called from | [CheckoutForm.jsx](../../../frontend/src/features/orders/CheckoutForm.jsx), and [HttpOrderClient](../../../services/commerce-mcp-server/src/main/java/com/shop/commercemcp/infrastructure/HttpOrderClient.java) for the tool [prepare_order](../commerce-mcp-server/post-mcp-prepare-order.md) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`). `commerce-mcp-server` does not go through the gateway, so it has no limit here |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `items` | Required, 1 to 10 products. Each product only once |
| Body | `items[].productId` | Required |
| Body | `items[].quantity` | Required, 1 to 10 |
| Body | `address` | Can be missing. Then we use the address of the last order |
| Body | `address.fullName`, `address.city` | Required, up to 100 characters |
| Body | `address.street` | Required, up to 300 characters |
| Body | `address.mobile` | Required, 10 digits |
| Body | `address.pinCode` | Required, 6 digits |
| Body | `delivery` | Can be missing: a courier brings the order. The possible times come from [GET /api/delivery-slots](get-delivery-slots.md) |
| Body | `delivery.windowId`, `delivery.day` | Both required in `delivery` |
| Body | `couponCode` | Can be missing or empty. Up to 20 characters. Small letters are fine |

```json
{
  "items": [ { "productId": 16, "quantity": 2 } ],
  "address": { "fullName": "Test Customer", "mobile": "9000000000", "street": "1 Test Street", "city": "Chennai", "pinCode": "600001" },
  "delivery": { "windowId": 3, "day": "2026-12-29" },
  "couponCode": "SAVE10"
}
```

There is no price in the request. The server decides the price.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as QuoteController
    participant Q as QuoteService
    participant D as MySQL (orders)
    participant P as product-command-service
    participant I as inventory-service
    B->>C: POST /api/quotes
    C->>Q: createQuote(customer, items, address, delivery, coupon)
    alt A product is there twice
        Q-->>B: 409 DUPLICATE_PRODUCT
    end
    opt No address in the request
        Q->>D: Read the address of the last order
        Note over Q,D: No order yet: 409 ADDRESS_MISSING
    end
    opt With a delivery time
        Q->>D: Is this time possible, and is there a free place?
        Note over Q,D: No: 409 with the reason
    end
    opt With a coupon
        Q->>D: Find the coupon
        Note over Q,D: Not found: 409 COUPON_NOT_VALID
    end
    Q->>P: GET /internal/products (name, price, category)
    Q->>I: GET /internal/stock
    alt One of the two services does not answer
        Q-->>B: 503 SERVICE_UNAVAILABLE
    else A product is not sold, or there are too few pieces
        Q-->>B: 409 PRODUCT_NOT_AVAILABLE or NOT_ENOUGH_STOCK
    end
    opt With a coupon
        Q->>D: Check the coupon for this customer and these products
        Note over Q,D: Not possible: 409 with the reason
    end
    Q->>Q: Calculate the discount and the total
    Q->>D: Save the quote, valid for 15 minutes
    Q-->>C: Quote
    C-->>B: 201 Created with the quote
```

The price comes from the MySQL of `product-command-service` and not from the search, because the search can be some
seconds behind.

## Answer

`201 Created`. `total` is what the customer pays, so the discount is already gone.

```json
{
  "quoteId": "5b0c1f0e-6a55-4c1b-9d0e-2f6f2a1f7c11",
  "items": [
    { "productId": 16, "sku": "CHIPS-1", "name": "Potato Chips", "price": 50.00, "quantity": 2, "couponApplies": true }
  ],
  "address": { "fullName": "Test Customer", "mobile": "9000000000", "street": "1 Test Street", "city": "Chennai", "pinCode": "600001" },
  "deliveryTime": "Tuesday, 29 December, 10 am to 1 pm",
  "couponCode": "SAVE10",
  "discount": 10.00,
  "total": 90.00,
  "currency": "INR",
  "expiresAt": "2026-12-27T12:45:00Z"
}
```

| Status | Code | When |
|---|---|---|
| 409 | `DUPLICATE_PRODUCT` | The same product is in the list twice |
| 409 | `ADDRESS_MISSING` | No address in the request, and the customer has no order yet |
| 409 | `DELIVERY_TIME_NOT_POSSIBLE` | We do not deliver at this time, on this day or to this PIN code |
| 409 | `DELIVERY_TIME_FULL` | There is no free place at this time |
| 409 | `PRODUCT_NOT_AVAILABLE` | The product does not exist or is not sold now |
| 409 | `NOT_ENOUGH_STOCK` | There are too few pieces |
| 409 | `COUPON_NOT_VALID` | The coupon does not exist, is stopped or too old, or is for another customer |
| 409 | `COUPON_NOT_STARTED` | The first day of the coupon is later |
| 409 | `COUPON_WRONG_CATEGORY` | No product is from the category of the coupon |
| 409 | `COUPON_MINIMUM_NOT_REACHED` | The products cost too little for the coupon |
| 409 | `COUPON_ALREADY_USED` | This customer already has an order with the coupon |
| 409 | `COUPON_USED_UP` | Other customers used the coupon up |
| 503 | `SERVICE_UNAVAILABLE` | We cannot ask for the price or the stock now |

## Read the code

1. [QuoteController](../../../services/order-service/src/main/java/com/shop/order/api/QuoteController.java) `create`
2. [QuoteService](../../../services/order-service/src/main/java/com/shop/order/application/QuoteService.java) `createQuote`
3. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `check`
4. [HttpProductClient](../../../services/order-service/src/main/java/com/shop/order/infrastructure/HttpProductClient.java) `getProducts`
5. [HttpStockClient](../../../services/order-service/src/main/java/com/shop/order/infrastructure/HttpStockClient.java) `getStock`
6. [CouponService](../../../services/order-service/src/main/java/com/shop/order/application/CouponService.java) `find`, `check`
7. [Quote](../../../services/order-service/src/main/java/com/shop/order/domain/Quote.java): the constructor calculates the total
