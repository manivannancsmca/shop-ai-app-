# Receive a result from the pretend payment company

`POST /api/payments/webhooks/sandbox`

A webhook: the pretend payment company calls us when a payment is finished. It has no login, so it signs each message
with a secret that only the two of us know.

| | |
|---|---|
| Who can call it | Everybody, but without the right signature nothing happens |
| Called from | [SandboxProviderController](../../../services/payment-service/src/main/java/com/shop/payment/sandbox/SandboxProviderController.java) `sendWebhook`. It calls port 8106 directly, not through the gateway |
| Service | `payment-service` (8106), MySQL |
| Limit | 120 calls per minute for a call through the gateway (route `payments`). The sandbox does not use the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Header | `X-Timestamp` | Required. Seconds since 1970. Not more than 5 minutes away from now |
| Header | `X-Signature` | Required, see "How the signature is checked" |
| Body | `eventId` | A new id for each message |
| Body | `reference` | Our id for this payment |
| Body | `status` | `SUCCEEDED` or `FAILED`. `PENDING` and `REFUNDED` change nothing |

```json
{
  "eventId": "9d2f6a31-7c0e-4b58-8e44-2a1b3c4d5e6f",
  "reference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
  "status": "SUCCEEDED"
}
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant X as Sandbox
    participant C as WebhookController
    participant W as WebhookSignature
    participant U as PaymentUpdateService
    participant D as MySQL (payments)
    X->>C: POST /api/payments/webhooks/sandbox with a signature
    C->>W: check(timestamp, body, signature)
    alt Wrong signature, or older than 5 minutes
        W-->>X: 401 INVALID_SIGNATURE
    end
    C->>U: webhookReceived(message)
    U->>D: Was this eventId handled before?
    alt Yes
        U-->>X: 200, nothing changes
    end
    U->>D: Remember the eventId and lock the payment
    alt No payment with this reference
        U-->>X: 404 NOT_FOUND
    end
    alt SUCCEEDED, and the payment is still open
        U->>D: Save SUCCEEDED and the event PaymentCompleted
    else SUCCEEDED, but the payment is CANCELLED or FAILED
        U->>D: Save REFUND_PENDING and the event PaidTooLate
    else FAILED, and the payment is still open
        U->>D: Save FAILED and the event PaymentFailed
    end
    C-->>X: 200
```

"Still open" means `NEW`, `STARTED` or `UNKNOWN`. All changes are in one transaction.

**How the signature is checked** (`WebhookSignature`):

1. Take the text `timestamp + "." + body`. The body must be exactly the text that was sent, so the controller reads it
   as a String and not as an object.
2. Make the HMAC-SHA256 of it with the secret `PAYMENT_WEBHOOK_SECRET` (16 or more characters), as hex.
3. Compare it with `X-Signature`, with a method that always needs the same time. So nobody can guess it step by step.
4. Only then look at the time. It is part of the signature, so nobody can change it and send an old message again.

## Answer

`200 OK` without a body.

| Status | Code | When |
|---|---|---|
| 401 | `INVALID_SIGNATURE` | The signature is wrong, or the message is too old |
| 404 | `NOT_FOUND` | We have no payment with this reference |

## After the answer

`PaymentCompleted` confirms the order, `PaymentFailed` cancels it. After `PaidTooLate`, `PaymentJob` sends the money
back, and the admins get an alert. See [Events](../events.md).

## Read the code

1. [WebhookController](../../../services/payment-service/src/main/java/com/shop/payment/api/WebhookController.java) `receive`
2. [WebhookSignature](../../../services/payment-service/src/main/java/com/shop/payment/application/WebhookSignature.java) `check`, `sign`
3. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `webhookReceived`, `saveResult`
4. [PaymentEventService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentEventService.java) `saveEvent`
