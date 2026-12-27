# Pretend company: send a part of the money back

`POST /sandbox/payments/{reference}/partial-refunds`

The shop uses this for a returned product. The payment stays `SUCCEEDED`, and the refund gets its own row.
The same `refundReference` always means the same refund, so the shop can safely try again.

| | |
|---|---|
| Who can call it | Everybody on this computer, without a login. There is no route in the gateway, and port 8106 is open only for this computer |
| Called from | [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `refundPart`, started by `PaymentJob` |
| Service | `payment-service` (8106), MySQL (tables `sandbox_payments` and `sandbox_refunds`) |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `reference` | The reference of the payment |
| Body | `refundReference` | The id of the shop for this refund |
| Body | `amount` | In rupees |

The code does not check the body, also not if the amount is too high. The shop checks that before, when the returned
product arrives (`returnReceived`).

```json
{ "refundReference": "c7a1e5d2-4b3f-4f0a-9c8d-6e5f4a3b2c1d", "amount": 50.0000 }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant J as PaymentJob
    participant X as SandboxProviderController
    participant D as MySQL (payments)
    loop Every 10 seconds, for each refund with PENDING
        J->>X: POST /sandbox/payments/{reference}/partial-refunds (through HttpPaymentProvider)
        X->>D: Read the payment
        alt No such payment
            X-->>J: 404 NOT_FOUND
        else It is not SUCCEEDED
            X-->>J: 409 NOT_PAID
        end
        X->>D: Save the refund with the id refundReference
        X-->>J: 200 with the refund
        J->>D: Save DONE for the shop and the event RefundCompleted
    end
```

If the call does not work, the refund of the shop stays `PENDING`, and the job tries again.

## Answer

`200 OK`. Here `reference` is the id of the refund.

```json
{
  "reference": "c7a1e5d2-4b3f-4f0a-9c8d-6e5f4a3b2c1d",
  "paymentReference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
  "amount": 50.0000
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The pretend company does not know this payment |
| 409 | `NOT_PAID` | The payment is not `SUCCEEDED` |

## After the answer

The shop sends `RefundCompleted` with the number of the return. The return becomes refunded, and the customer gets an
email. See [Events](../events.md).

## Read the code

1. [PaymentJob](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/PaymentJob.java) `sendReturnRefunds`
2. [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `refundPart`
3. [SandboxProviderController](../../../services/payment-service/src/main/java/com/shop/payment/sandbox/SandboxProviderController.java) `refundPart`
4. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `returnReceived`, `markReturnRefunded`
