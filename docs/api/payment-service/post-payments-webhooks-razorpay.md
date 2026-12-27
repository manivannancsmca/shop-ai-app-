# Receive a message from Razorpay

`POST /api/payments/webhooks/razorpay`

A webhook: Razorpay calls us when something happened with a payment. We do not believe the content. The message only
tells us "something is new", and then we ask Razorpay for the result.

| | |
|---|---|
| Who can call it | Everybody, but without the right signature nothing happens |
| Called from | Razorpay, from the internet. It cannot call `localhost`. So on your own computer nothing comes here, and [the check](post-payments-orders-orderid-check.md) and `PaymentJob` do the work |
| Service | `payment-service` (8106), MySQL, and Razorpay |
| Limit | 120 calls per minute for each IP address (route `payments`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Header | `X-Razorpay-Signature` | Required, see "How the signature is checked" |
| Body | `payload.payment.entity.order_id` | The id of the order at Razorpay. This is the only field that we read |

```json
{ "payload": { "payment": { "entity": { "order_id": "order_..." } } } }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant R as Razorpay
    participant C as RazorpayWebhookController
    participant P as PaymentProvider
    participant U as PaymentUpdateService
    participant D as MySQL (payments)
    R->>C: POST /api/payments/webhooks/razorpay with a signature
    C->>C: checkSignature(signature, body)
    alt Wrong signature, or we have no webhook secret
        C-->>R: 401 INVALID_SIGNATURE
    end
    alt The message is not about a payment, or has no order_id
        C-->>R: 200, nothing changes
    end
    C->>D: Find our payment for this Razorpay order (razorpay_orders)
    alt Not found, it belongs to another shop with the same Razorpay account
        C-->>R: 200, nothing changes
    end
    C->>P: getStatus(reference)
    P->>R: GET /orders/{id}/payments
    opt The bank only reserved the money
        P->>R: POST /payments/{id}/capture (take the money)
    end
    alt Razorpay does not answer
        P-->>R: 503 PROVIDER_UNAVAILABLE
    end
    C->>U: saveResult(reference, result)
    U->>D: If the result is new: save the status and the event, in one transaction
    C-->>R: 200
```

**How the signature is checked** (`checkSignature`):

1. Is `RAZORPAY_WEBHOOK_SECRET` empty? Then every message gets a 401.
2. Make the HMAC-SHA256 of the body with this secret, as hex. The body must be exactly the text that was sent, so the
   controller reads it as a String.
3. Compare it with the header, with a method that always needs the same time.

There is no check of the time as in [the sandbox webhook](post-payments-webhooks-sandbox.md). It is not necessary: we
always ask for the result of now. So an old message, or the same message twice, does no harm.

## Answer

`200 OK` without a body.

| Status | Code | When |
|---|---|---|
| 401 | `INVALID_SIGNATURE` | The signature is wrong, or `RAZORPAY_WEBHOOK_SECRET` is not set |
| 503 | `PROVIDER_UNAVAILABLE` | We asked Razorpay for the result and got no answer. `PaymentJob` asks again later |

## After the answer

`PaymentCompleted` confirms the order. If the order was cancelled before, it is `PaidTooLate`: then `PaymentJob` sends
the money back, and the admins get an alert. See [Events](../events.md).

## Read the code

1. [RazorpayWebhookController](../../../services/payment-service/src/main/java/com/shop/payment/razorpay/RazorpayWebhookController.java) `receive`, `checkSignature`, `sign`
2. [RazorpayPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/razorpay/RazorpayPaymentProvider.java) `getStatus`
3. [RazorpayClient](../../../services/payment-service/src/main/java/com/shop/payment/razorpay/RazorpayClient.java) `getPayments`, `capture`
4. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `saveResult`
