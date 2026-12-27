# Get all paid orders of one month

`GET /api/admin/payments/paid`

Gives all payments of one month where the money arrived, without pages. The website makes a CSV file for the
bookkeeping with it.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [PaymentFileButton.jsx](../../../frontend/src/features/admin/PaymentFileButton.jsx) |
| Service | `payment-service` (8106), MySQL |
| Limit | 120 calls per minute (route `payments`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Query | `month` | Required, for example `2026-12` |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminPaymentController
    participant S as AdminPaymentService
    participant D as MySQL (payments)
    B->>C: GET /api/admin/payments/paid?month=2026-12
    C->>S: listPaid(month)
    S->>D: Read the payments of this month where the money arrived, the oldest order first
    C->>S: listRefunds(payments)
    S->>D: Read all refunds of these payments with one query
    C-->>B: 200 with the list
```

- We do not save when the money arrived. So the month is the month when the customer opened the payment page.
- A month starts at midnight in India.
- Payments that were refunded later are in the list too (`REFUND_PENDING` and `REFUNDED`).

## Answer

`200 OK` with a list. It is empty if nobody paid in this month.

```json
[
  {
    "id": 7,
    "orderId": 10007,
    "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
    "reference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
    "amount": 100.0000,
    "currency": "INR",
    "status": "SUCCEEDED",
    "startedAt": "2026-12-27T12:31:00Z",
    "refunded": 0,
    "refunds": []
  }
]
```

No special errors.

## Read the code

1. [PaymentFileButton.jsx](../../../frontend/src/features/admin/PaymentFileButton.jsx) `PaymentFileButton`
2. [AdminPaymentController](../../../services/payment-service/src/main/java/com/shop/payment/api/AdminPaymentController.java) `listPaid`, `addRefunds`
3. [AdminPaymentService](../../../services/payment-service/src/main/java/com/shop/payment/application/AdminPaymentService.java) `listPaid`, `startOf`, `listRefunds`
4. [PaymentRepository](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentRepository.java) `findStartedBetween`
