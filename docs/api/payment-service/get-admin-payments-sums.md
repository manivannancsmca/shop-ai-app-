# Add up the payments of all customers

`GET /api/admin/payments/sums`

Gives two sums for the same filters as [the list](get-admin-payments.md): the money that arrived, and the part of it
that is already back at the customers. The sums are for all pages.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | Nobody in our code. The page "Payments" uses [POST /api/admin/payments/search/sums](post-admin-payments-search-sums.md) |
| Service | `payment-service` (8106), MySQL |
| Limit | 120 calls per minute (route `payments`) |

## Request

All of them are optional.

| Where | Name | Rule |
|---|---|---|
| Query | `q` | Up to 200 characters. An order number (`KD-10007` or `10007`), or the beginning of a payment reference |
| Query | `status` | `NEW`, `STARTED`, `UNKNOWN`, `SUCCEEDED`, `FAILED`, `CANCELLED`, `REFUND_PENDING` or `REFUNDED` |
| Query | `customerId` | Only the payments of this customer |
| Query | `orderId` | Only the payment of this order |
| Query | `from`, `to` | Days, for example `2026-12-27`. Both days are included. It is the day when the customer opened the payment page, in the time of India |
| Query | `minPrice`, `maxPrice` | Amounts from 0, with up to 2 decimal places. Both are included |
| Query | `sort`, `desc` | The code accepts them, but they change nothing |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as Admin
    participant C as AdminPaymentController
    participant S as AdminPaymentService
    participant D as MySQL (payments)
    A->>C: GET /api/admin/payments/sums
    C->>S: sumPayments(filters)
    S->>D: Sum of all payments where the money arrived
    S->>D: Sum of the payments of cancelled orders (REFUNDED)
    S->>D: Sum of the finished refunds for returned products
    S-->>C: paid, and refunded = the last two sums together
    C-->>A: 200 with the two sums
```

"The money arrived" means one of these: `SUCCEEDED`, `REFUND_PENDING` or `REFUNDED`.

## Answer

`200 OK`. The money that is left for the shop is `paid` minus `refunded`.

```json
{ "paid": 57990.0000, "refunded": 100.0000 }
```

| Status | Code | When |
|---|---|---|
| 400 | none | A broken rule from the table above. Here the answer has no `VALIDATION_FAILED` |

## Read the code

1. [AdminPaymentController](../../../services/payment-service/src/main/java/com/shop/payment/api/AdminPaymentController.java) `sum`
2. [AdminPaymentService](../../../services/payment-service/src/main/java/com/shop/payment/application/AdminPaymentService.java) `sumPayments`
3. [PaymentRepository](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentRepository.java) `sumAmounts`
4. [RefundRepository](../../../services/payment-service/src/main/java/com/shop/payment/application/RefundRepository.java) `sumAmounts`
