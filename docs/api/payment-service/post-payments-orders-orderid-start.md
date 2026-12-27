# Start to pay for an order

`POST /api/payments/orders/{orderId}/start`

The customer clicked "Pay". The answer says where the customer pays: in a window of Razorpay, or on the page of our
pretend payment company ("sandbox"). We never see card data. The customer can call this again if something went wrong.

| | |
|---|---|
| Who can call it | A customer, only for the own orders |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`usePayment`) |
| Service | `payment-service` (8106), MySQL, and the payment company |
| Limit | 120 calls per minute (route `payments`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `orderId` | The id of the order, for example `10007` |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant S as PaymentService
    participant D as MySQL (payments)
    participant P as PaymentProvider
    participant R as Razorpay
    participant X as Sandbox (port 8106)
    B->>S: POST /api/payments/orders/10007/start (through PaymentController)
    S->>D: Read the payment of this order and this customer
    alt No such payment
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Lock the payment and save STARTED and the time
    alt It is already paid, failed, cancelled or refunded
        S-->>B: 409 PAYMENT_NOT_POSSIBLE
    end
    S->>P: createPayment(reference, amount, currency)
    alt Razorpay keys are set
        P->>D: Is there a Razorpay order for this reference?
        opt No, this is the first click
            P->>R: POST /orders (amount in paise)
            P->>D: Save the id of the Razorpay order
        end
        P-->>S: Values for the payment window
    else No keys
        P->>X: POST /sandbox/payments
        X-->>P: Address of the payment page
        P-->>S: Address of the payment page
    end
    alt The payment company does not answer
        S->>D: Save UNKNOWN
        S-->>B: 503 PROVIDER_UNAVAILABLE
    end
    S-->>B: 200 with the window or the address
```

No database transaction is open while we wait for the payment company.

**Which payment company is used?** `RazorpayConfig` decides it once, when `payment-service` starts:

| Settings in `infra\.env` | Used |
|---|---|
| `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET` are set | Razorpay. With a key that starts with `rzp_test_`, no real money moves |
| Both are empty | The pretend company, see [POST /sandbox/payments](post-sandbox-payments.md) |
| Only one of them is set | `payment-service` does not start |

Orders that were paid with pretend money before we had the keys still work. They have no row in the table
`razorpay_orders`, so their result and their refund still come from the pretend company.

## Answer

`200 OK`. One of the two fields is always `null`. With Razorpay, the browser opens the payment window with these values.
`amount` is in paise here: 10000 means 100 rupees. Nothing in it is secret.

```json
{
  "paymentUrl": null,
  "paymentWindow": { "keyId": "rzp_test_...", "providerOrderId": "order_...", "amount": 10000, "currency": "INR" }
}
```

With the pretend company, the browser goes to this address:

```json
{
  "paymentUrl": "http://localhost:8106/sandbox-pay.html?reference=3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
  "paymentWindow": null
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The order belongs to somebody else, or the stock is not reserved yet. The website tries again up to 5 times, with 1 second between |
| 409 | `PAYMENT_NOT_POSSIBLE` | The payment is not `NEW`, `STARTED` or `UNKNOWN` any more |
| 503 | `PROVIDER_UNAVAILABLE` | The payment company does not answer or refuses our call. The customer can try again |

The gateway counts these calls. If too many checkouts end with a 5xx error, the admins get an alert.

## After the answer

The customer pays at the payment company. We get the result in one of three ways: the website calls
[the check](post-payments-orders-orderid-check.md) (only with Razorpay), the company calls our webhook
([Razorpay](post-payments-webhooks-razorpay.md) or [sandbox](post-payments-webhooks-sandbox.md)), or `PaymentJob` asks.
It asks every 30 seconds for payments that started 1 to 60 minutes ago, and every 15 minutes for up to one day.
All of them use `saveResult`. It sends `PaymentCompleted`, `PaymentFailed` or `PaidTooLate`,
see [Events](../events.md).

## Read the code

1. [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) `usePayment`
2. [PaymentController](../../../services/payment-service/src/main/java/com/shop/payment/api/PaymentController.java) `start`
3. [PaymentService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentService.java) `startPayment`
4. [RazorpayConfig](../../../services/payment-service/src/main/java/com/shop/payment/razorpay/RazorpayConfig.java) `paymentProvider`
5. [RazorpayPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/razorpay/RazorpayPaymentProvider.java) `createPayment`
6. [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `createPayment`
7. [PaymentJob](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/PaymentJob.java) `askForMissingResults`, `askForOldResults`
