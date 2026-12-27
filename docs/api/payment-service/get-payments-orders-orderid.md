# See the payment of an order

`GET /api/payments/orders/{orderId}`

Gives the amount and the status of the payment of one order. It only reads our own database and does not ask the
payment company. To ask the payment company, use [the check](post-payments-orders-orderid-check.md).

| | |
|---|---|
| Who can call it | A customer, only for the own orders |
| Called from | Nobody in our code. The website only uses [start](post-payments-orders-orderid-start.md) and [check](post-payments-orders-orderid-check.md) |
| Service | `payment-service` (8106), MySQL |
| Limit | 120 calls per minute (route `payments`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `orderId` | The id of the order, for example `10007` (not `KD-10007`) |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as Customer
    participant C as PaymentController
    participant S as PaymentService
    participant D as MySQL (payments)
    A->>C: GET /api/payments/orders/10007
    C->>S: getPayment(customer in the token, order)
    S->>D: Read the payment with this order AND this customer
    alt No such payment
        S-->>A: 404 NOT_FOUND
    end
    S-->>C: Payment
    C-->>A: 200 with the payment
```

## Answer

`200 OK`

```json
{ "orderId": 10007, "amount": 100.0000, "currency": "INR", "status": "NEW" }
```

| `status` | Meaning |
|---|---|
| `NEW` | The stock is reserved, the customer can pay now |
| `STARTED` | The customer clicked "Pay" |
| `UNKNOWN` | The payment company did not answer. We ask again later |
| `SUCCEEDED` | The money is here |
| `FAILED` | The payment company said no |
| `CANCELLED` | The order was cancelled before the customer paid |
| `REFUND_PENDING` | We must send the money back |
| `REFUNDED` | The money was sent back |

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The order belongs to somebody else, does not exist, or is only some seconds old: the payment is made after the stock is reserved |

## Read the code

1. [PaymentController](../../../services/payment-service/src/main/java/com/shop/payment/api/PaymentController.java) `get`
2. [PaymentService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentService.java) `getPayment`
3. [PaymentStatus](../../../services/payment-service/src/main/java/com/shop/payment/domain/PaymentStatus.java)
4. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `stockReserved` makes the payment
