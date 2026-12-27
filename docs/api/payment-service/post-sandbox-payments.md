# Pretend company: prepare a payment

`POST /sandbox/payments`

The "sandbox" is a pretend payment company, only for development. No real money moves. It runs inside
`payment-service`, but the shop talks to it over HTTP, as it would to a real company.

| | |
|---|---|
| Who can call it | Everybody on this computer, without a login. There is no route in the gateway, and port 8106 is open only for this computer |
| Called from | [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `createPayment`, when a customer [starts to pay](post-payments-orders-orderid-start.md) and there are no Razorpay keys |
| Service | `payment-service` (8106), MySQL (table `sandbox_payments`) |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `reference` | The id of the shop for this payment. The same reference always means the same payment |
| Body | `amount` | In rupees |
| Body | `currency` | For example `INR` |

The code does not check these fields, because only our own service sends them.

```json
{ "reference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10", "amount": 100.0000, "currency": "INR" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant S as HttpPaymentProvider
    participant X as SandboxProviderController
    participant D as MySQL (payments)
    S->>X: POST /sandbox/payments
    alt The shop has Razorpay keys
        X-->>S: 409 SANDBOX_OFF
    end
    X->>D: Is there a payment with this reference?
    opt No
        X->>D: Save it with the status PENDING
    end
    X-->>S: 200 with the address of the payment page
```

## Answer

`200 OK`. The browser of the customer goes to this address. The page is `sandbox-pay.html`.

```json
{ "paymentUrl": "http://localhost:8106/sandbox-pay.html?reference=3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10" }
```

| Status | Code | When |
|---|---|---|
| 409 | `SANDBOX_OFF` | The shop uses Razorpay, so nobody may pay with pretend money |

## Read the code

1. [HttpPaymentProvider](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpPaymentProvider.java) `createPayment`
2. [SandboxProviderController](../../../services/payment-service/src/main/java/com/shop/payment/sandbox/SandboxProviderController.java) `create`, `checkIsUsed`
3. [RazorpayConfig](../../../services/payment-service/src/main/java/com/shop/payment/razorpay/RazorpayConfig.java) `paymentProvider`: when the sandbox is used
