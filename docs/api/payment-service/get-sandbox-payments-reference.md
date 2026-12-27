# Pretend company: see a payment

`GET /sandbox/payments/{reference}`

Gives a payment as the pretend payment company sees it. The shop asks here "did the customer pay?", and the payment
page shows the amount with it.

| | |
|---|---|
| Who can call it | Everybody on this computer, without a login. There is no route in the gateway, and port 8106 is open only for this computer |
| Called from | [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `getStatus` (for `PaymentJob` and [the check](post-payments-orders-orderid-check.md)), and [sandbox-pay.html](../../../services/payment-service/src/main/resources/static/sandbox-pay.html) |
| Service | `payment-service` (8106), MySQL (table `sandbox_payments`) |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `reference` | The id that the shop sent with [POST /sandbox/payments](post-sandbox-payments.md) |

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant S as HttpPaymentProvider
    participant X as SandboxProviderController
    participant D as MySQL (payments)
    S->>X: GET /sandbox/payments/{reference}
    X->>D: Read the payment
    alt No such payment
        X-->>S: 404 NOT_FOUND
        Note over S: For the shop this means PENDING: the customer never saw a payment page
    end
    X-->>S: 200 with the payment
```

This works also when the shop uses Razorpay. Then it answers for payments from the time before the keys.

## Answer

`200 OK`. `status` is `PENDING`, `SUCCEEDED`, `FAILED` or `REFUNDED`.

```json
{
  "reference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
  "amount": 100.0000,
  "currency": "INR",
  "status": "PENDING"
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The pretend company does not know this reference |

## Read the code

1. [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `getStatus`
2. [SandboxProviderController](../../../services/payment-service/src/main/java/com/shop/payment/sandbox/SandboxProviderController.java) `get`, `find`
