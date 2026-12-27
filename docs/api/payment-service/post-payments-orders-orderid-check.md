# Ask if an order is paid now

`POST /api/payments/orders/{orderId}/check`

The website calls this when the Razorpay window closes, so the customer does not wait for `PaymentJob`.
We never believe the browser: `payment-service` asks the payment company for the result.

| | |
|---|---|
| Who can call it | A customer, only for the own orders |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`usePayment`), only with Razorpay |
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
    participant P as PaymentProvider
    participant U as PaymentUpdateService
    participant D as MySQL (payments)
    B->>S: POST /api/payments/orders/10007/check (through PaymentController)
    S->>D: Read the payment of this order and this customer
    alt No such payment
        S-->>B: 404 NOT_FOUND
    else Never started, or already SUCCEEDED
        S-->>B: 200, there is nothing to ask
    end
    S->>P: getStatus(reference)
    alt The payment company does not answer
        S->>S: Only write a warning into the log
    else It answers
        S->>U: saveResult(reference, result)
        U->>D: Lock the payment
        U->>D: If the result is new: save the status and the event, in one transaction
    end
    S->>D: Read the payment again
    S-->>B: 200 with the payment
```

**With Razorpay**, `getStatus` reads all payments of the Razorpay order. If the bank only reserved the money, we take
it now ("capture"). A refused card is not the end, because the customer can try another one. So Razorpay never gives
us the result `FAILED`. **With the pretend company**, `getStatus` calls
[GET /sandbox/payments/{reference}](get-sandbox-payments-reference.md).

## Answer

`200 OK` with the status that we know now. It can still be `STARTED`: then the customer did not pay yet, or the payment
company did not answer.

```json
{ "orderId": 10007, "amount": 100.0000, "currency": "INR", "status": "SUCCEEDED" }
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no payment for this order, or it belongs to somebody else |

There is no error if the payment company is down. `PaymentJob` asks again later.

## After the answer

If the result was new, an event tells the other services: `PaymentCompleted` (the order is confirmed), `PaymentFailed`
(the order is cancelled) or `PaidTooLate` (the order was cancelled before, so the money goes back).
See [Events](../events.md).

## Read the code

1. [PaymentController](../../../services/payment-service/src/main/java/com/shop/payment/api/PaymentController.java) `check`
2. [PaymentService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentService.java) `checkPayment`
3. [RazorpayPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/razorpay/RazorpayPaymentProvider.java) `getStatus`
4. [PaymentUpdateService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentUpdateService.java) `saveResult`
