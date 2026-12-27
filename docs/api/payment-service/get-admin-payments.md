# List the payments of all customers

`GET /api/admin/payments`

Gives one page of payments with their refunds. It reads MySQL, so it is always up to date, but it does not know
the names of the customers. The page "Payments" uses [the search](post-admin-payments-search.md) instead.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [AdminOrderPage.jsx](../../../frontend/src/features/admin/AdminOrderPage.jsx) (the payment of one order), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (only the number of payments with the status `UNKNOWN`) |
| Service | `payment-service` (8106), MySQL |
| Limit | 120 calls per minute (route `payments`) |

## Request

All of them are optional. They are in the address, after the `?`.

| Where | Name | Rule |
|---|---|---|
| Query | `q` | Up to 200 characters. An order number (`KD-10007` or `10007`), or the beginning of a payment reference |
| Query | `status` | `NEW`, `STARTED`, `UNKNOWN`, `SUCCEEDED`, `FAILED`, `CANCELLED`, `REFUND_PENDING` or `REFUNDED` |
| Query | `customerId` | Only the payments of this customer |
| Query | `orderId` | Only the payment of this order |
| Query | `from`, `to` | Days, for example `2026-12-27`. Both days are included. It is the day when the customer opened the payment page, in the time of India |
| Query | `minPrice`, `maxPrice` | Amounts from 0, with up to 2 decimal places. Both are included |
| Query | `sort` | `orderId`, `startedAt`, `amount` or `status`. Without it, the newest order comes first |
| Query | `desc` | Only together with `sort`. `true`: the biggest or the newest first. Without it: `false` |
| Query | `page` | 0 or more. Without it: 0 |
| Query | `size` | 1 to 100. Without it: 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminPaymentController
    participant S as AdminPaymentService
    participant D as MySQL (payments)
    B->>C: GET /api/admin/payments?orderId=10007
    C->>S: listPayments(filters, page, size)
    alt sort is not one of the four columns
        S-->>B: 400
    end
    S->>D: Read one page of payments, and count all of them
    C->>S: listRefunds(payments)
    S->>D: Read the refunds of all these payments with one query
    C-->>B: 200 with the page
```

## Answer

`200 OK`. `total` is the number of payments on all pages.

```json
{
  "payments": [
    {
      "id": 7,
      "orderId": 10007,
      "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "reference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
      "amount": 100.0000,
      "currency": "INR",
      "status": "SUCCEEDED",
      "startedAt": "2026-12-27T12:31:00Z",
      "refunded": 50.0000,
      "refunds": [
        { "returnId": 3, "amount": 50.0000, "status": "DONE", "createdAt": "2026-12-28T09:00:00Z" }
      ]
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

`refunds` has only the refunds for returned products. After a cancelled order it is empty, the status is `REFUNDED`,
and `refunded` is the whole amount. `startedAt` is `null` if the customer never opened the payment page.

| Status | Code | When |
|---|---|---|
| 400 | none | `sort` has another value than the four columns. Here also a wrong `size` or another broken rule gives a 400 without `VALIDATION_FAILED` |

## Read the code

1. [AdminPaymentController](../../../services/payment-service/src/main/java/com/shop/payment/api/AdminPaymentController.java) `list`, `addRefunds`
2. [AdminPaymentService](../../../services/payment-service/src/main/java/com/shop/payment/application/AdminPaymentService.java) `listPayments`, `listRefunds`
3. [PaymentRepository](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentRepository.java) `search`
4. [AdminPaymentResponse](../../../services/payment-service/src/main/java/com/shop/payment/api/AdminPaymentResponse.java) `from`
