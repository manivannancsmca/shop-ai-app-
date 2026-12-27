# Pretend company: send the whole amount back

`POST /sandbox/payments/{reference}/refund`

The shop uses this when a paid order was cancelled. A second call does no harm: the payment stays `REFUNDED`.
For one returned product, see [partial refunds](post-sandbox-payments-reference-partial-refunds.md).

| | |
|---|---|
| Who can call it | Everybody on this computer, without a login. There is no route in the gateway, and port 8106 is open only for this computer |
| Called from | [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `refund`, started by `PaymentJob` |
| Service | `payment-service` (8106), MySQL (table `sandbox_payments`) |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `reference` | The reference of the payment |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant J as PaymentJob
    participant X as SandboxProviderController
    participant D as MySQL (payments)
    loop Every 10 seconds, for each payment with REFUND_PENDING
        J->>X: POST /sandbox/payments/{reference}/refund (through HttpPaymentProvider)
        X->>D: Read the payment
        alt No such payment
            X-->>J: 404 NOT_FOUND
        else It is PENDING or FAILED
            X-->>J: 409 NOT_PAID
        end
        X->>D: Save REFUNDED
        X-->>J: 200 with the payment
        J->>D: Save REFUNDED for the shop and the event RefundCompleted
    end
```

If the call does not work, the payment of the shop stays `REFUND_PENDING`, and the job tries again.
This works also when the shop uses Razorpay, for orders that were paid before.

## Answer

`200 OK`

```json
{
  "reference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
  "amount": 100.0000,
  "currency": "INR",
  "status": "REFUNDED"
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The pretend company does not know this reference |
| 409 | `NOT_PAID` | The payment is `PENDING` or `FAILED` |

## After the answer

The shop sends `RefundCompleted`. The order becomes refunded, and the customer gets an email.
See [Events](../events.md).

## Read the code

1. [PaymentJob](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/PaymentJob.java) `sendRefunds`
2. [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `refund`
3. [SandboxProviderController](../../../services/payment-service/src/main/java/com/shop/payment/sandbox/SandboxProviderController.java) `refund`
4. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `markRefunded`
