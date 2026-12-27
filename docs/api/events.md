# Events: what happens after the answer

Many APIs answer at once and leave the rest to other services. They tell them with an *event* in Kafka.
This page shows how an event travels, and who sends and reads each event.

## How an event travels

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as Service A
    participant D as MySQL of service A
    participant C as Debezium
    participant K as Kafka
    participant B as Service B
    A->>D: Save the change and the event (table outbox_event) in one transaction
    Note over A: The API answers now
    C->>D: Sees the new row
    C->>K: Sends the event to the topic
    K->>B: The listener receives the event
    B->>B: Was this event handled before? Then do nothing
    B->>B: Do the work
    alt The message cannot be read
        B->>K: Move it to the topic with "-dlt" at the end at once
    else The work fails
        B->>B: Try again after 1, 2, 4 and 8 seconds
        B->>K: Still not possible: move it to the "-dlt" topic too
        Note over B,K: An admin sees it on the page "Failed messages" and can send it again
    end
```

One exception: if Elasticsearch is down, `product-query-service` tries the same product event every 5 seconds until it
works. The next events would fail too.

Because the change and the event are in one transaction, there is never a change without its event.

These events do not use the outbox. The service sends them directly to Kafka: `wishlist.events.v1` from
`cart-service` (it has no MySQL), and `ai.usage.v1`.

## Orders: `order.events.v1`

`order-service` sends these events.

| Event | Sent when | Who does something |
|---|---|---|
| `OrderPlaced` | The customer orders | `inventory-service` reserves the stock. `cart-service` removes the products from the cart |
| `OrderConfirmed` | The payment arrived | `inventory-service`: the products are really sold |
| `OrderPacked` | An admin packed the order | Only the email |
| `OrderShipped` | An admin sent the order | `inventory-service`: the products left the shop |
| `OrderDelivered` | An admin marked it as delivered | `product-command-service`: the customer may write a review now |
| `OrderCancelled` | The customer, an admin or the 15 minutes limit | `inventory-service` puts the products back. `payment-service` stops the payment, or sends the money back |
| `ReturnRequested`, `ReturnAccepted`, `ReturnRefused`, `ReturnCancelled` | A return moves on | Only the email |
| `ReturnSent` | The customer saved the tracking number of the parcel | Nobody. It is only in the history of the order |
| `ReturnReceived` | The product is back | `inventory-service` takes the good pieces back. `payment-service` sends the money back |

`notification-service` writes a message and an email to the customer for all of them, but not for `ReturnSent` and
`ReturnReceived`. When the product is back, the email comes with `RefundCompleted`
([NotificationService](../../services/notification-service/src/main/java/com/shop/notification/application/NotificationService.java),
`orderChanged`).
With each event, the open order lists of the admins also load again, see
[GET /api/admin/live-orders](notification-service/get-admin-live-orders.md).

## Stock: `inventory.events.v1`

`inventory-service` sends these events.

| Event | Sent when | Who does something |
|---|---|---|
| `StockReserved` | There is enough stock for the whole order | `order-service`: status `STOCK_RESERVED`. `payment-service`: the customer can pay now |
| `StockRejected` | One product is missing | `order-service` cancels the order |
| `StockReleased` | The products of a cancelled order are back | `order-service` writes it in the history of the order |

## Payments: `payment.events.v1`

`payment-service` sends these events.

| Event | Sent when | Who does something |
|---|---|---|
| `PaymentCompleted` | The money arrived | `order-service` confirms the order |
| `PaymentFailed` | The payment did not work | `order-service` cancels the order |
| `PaidTooLate` | The money arrived after the order was cancelled | `order-service` writes it in the history. `notification-service` makes an alert for the admins |
| `RefundCompleted` | The money is back | `order-service` marks the order or the return as refunded. `notification-service` writes to the customer |

## Products: `product.events.v1`

`product-command-service` sends these events, but only for products that customers can see.

| Event | Sent when |
|---|---|
| `ProductPublished`, `ProductUpdated`, `PriceChanged`, `ProductRetired` | An admin changes a product |

All readers do the same with each of them: they save the new data in their own copy.

| Reader | What it keeps |
|---|---|
| `product-query-service` | The product for the search, in Elasticsearch |
| `cart-service` | Name, price and photo for the cart and the wishlist. If the price is lower, it sends `PriceDropped` |
| `inventory-service` | Name and product number for the stock list |

## Customers: `customer.events.v1`

`identity-service` sends these events.

| Event | Sent when | Who does something |
|---|---|---|
| `CustomerChanged` | A new name or email address | `payment-service` updates its search |
| `CustomerDeleted` | The customer deleted the account | `cart-service`, `order-service`, `product-command-service` and `notification-service` delete the personal data. `payment-service` updates its search |
| `PasswordChanged` | A new password | `notification-service` sends an email |
| `EmailChangeRequested` | The customer wants another email address | `notification-service` sends an email |

## Wishlist: `wishlist.events.v1`

| Event | Sent when | Who does something |
|---|---|---|
| `PriceDropped` | `cart-service` sees a lower price for a product on a wishlist | `notification-service` sends an email |

## AI: `ai.usage.v1`

`ai-governance-service` reads all of these events and saves them for the admin pages about the AI.

| Event | Sender | Sent when |
|---|---|---|
| `AiUsageRecorded` | `ai-assistant-service` | The chat model was used. Questions of admins do not count |
| `GuardrailTriggered` | `ai-assistant-service` | A question or an answer was stopped, or personal data was hidden |
| `AnswerRated` | `ai-assistant-service` | The customer rated an answer |
| `AnswerPicked` | `ai-assistant-service` | An answer was picked for a check by a person |
| `ToolCalled` | `commerce-mcp-server` | An AI application used a tool |
