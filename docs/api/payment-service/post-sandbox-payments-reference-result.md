# Pretend company: the customer pays, or the payment fails

`POST /sandbox/payments/{reference}/result`

The customer clicks "Pay now" or "Payment fails" on the page of the pretend company. The company saves the result and
tells it to the shop with a webhook.

| | |
|---|---|
| Who can call it | Everybody on this computer, without a login. There is no route in the gateway, and port 8106 is open only for this computer |
| Called from | [sandbox-pay.html](../../../services/payment-service/src/main/resources/static/sandbox-pay.html). It calls port 8106 directly |
| Service | `payment-service` (8106), MySQL (table `sandbox_payments`) |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `reference` | The reference of the payment |
| Query | `success` | Required. `true`: paid. `false`: the payment fails |
| Query | `sendWebhook` | Optional. Without it: `true`. Use `false` to test what happens when the message to the shop gets lost |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser (sandbox-pay.html)
    participant X as SandboxProviderController
    participant D as MySQL (payments)
    participant W as WebhookController (the shop)
    B->>X: POST /sandbox/payments/{reference}/result?success=true
    alt The shop has Razorpay keys
        X-->>B: 409 SANDBOX_OFF
    end
    X->>D: Read the payment
    alt No such payment
        X-->>B: 404 NOT_FOUND
    else It is not PENDING
        X-->>B: 409 ALREADY_FINISHED
    end
    X->>D: Save SUCCEEDED or FAILED
    opt sendWebhook is true
        X->>X: Sign the message (HMAC-SHA256 of time and body)
        X->>W: POST /api/payments/webhooks/sandbox
        Note over X,W: If the shop does not accept it, there is only a warning in the log
    end
    X-->>B: 200 with the payment
```

How the shop checks the signature: see [the sandbox webhook](post-payments-webhooks-sandbox.md).

## Answer

`200 OK`

```json
{
  "reference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
  "amount": 100.0000,
  "currency": "INR",
  "status": "SUCCEEDED"
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The pretend company does not know this reference |
| 409 | `ALREADY_FINISHED` | The payment already has a result |
| 409 | `SANDBOX_OFF` | The shop uses Razorpay, so nobody may pay with pretend money |

## After the answer

With the webhook, the shop knows the result before the browser gets the answer. The order changes a moment later, with
the event `PaymentCompleted` or `PaymentFailed`, see [Events](../events.md). Without the webhook, `PaymentJob` asks for
the result. It runs every 30 seconds and asks for payments that started more than 1 minute ago.

## Read the code

1. [SandboxProviderController](../../../services/payment-service/src/main/java/com/shop/payment/sandbox/SandboxProviderController.java) `finish`, `checkIsUsed`, `sendWebhook`
2. [WebhookSignature](../../../services/payment-service/src/main/java/com/shop/payment/application/WebhookSignature.java) `sign`
3. [WebhookController](../../../services/payment-service/src/main/java/com/shop/payment/api/WebhookController.java) `receive`
4. [PaymentJob](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/PaymentJob.java) `askForMissingResults`
