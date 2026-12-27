# Copy all payments to the search again

`POST /api/admin/payments/search/rebuild`

Use it when something in the search is wrong. The answer comes at once, and the copy runs in the background.
The search works all the time, but it can show old names until the copy is finished.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | Nobody in our code. An admin can call it on the Swagger page |
| Service | `payment-service` (8106), MySQL. Later also Elasticsearch and `identity-service` |
| Limit | 120 calls per minute (route `payments`) |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as Admin
    participant C as PaymentSearchController
    participant Q as SearchQueue
    participant D as MySQL (payments)
    A->>C: POST /api/admin/payments/search/rebuild
    C->>Q: addAll()
    Q->>D: Delete all rows of payment_search_queue
    Q->>D: Add a row for every payment, in the same transaction
    C-->>A: 202 without a body
```

## Answer

`202 Accepted` without a body. It means: all payments are in the queue now.

No special errors.

## After the answer

No event is sent. `PaymentIndexJob` looks into the queue every second and copies the payments, the newest first.

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant J as PaymentIndexJob
    participant D as MySQL (payments)
    participant I as identity-service
    participant E as Elasticsearch
    loop Up to 20 times in one run, until the queue is empty
        J->>D: Read the next 500 rows of the queue, with payments and refunds
        J->>I: Ask for the names and emails (POST /internal/users/list)
        J->>E: Save the payments
        J->>D: Delete the 500 rows
    end
    Note over J,E: If one step fails, the rows stay in the queue. The job tries again after 30 seconds
```

The copy never deletes a payment from Elasticsearch, it only writes all of them again.

## Read the code

1. [PaymentSearchController](../../../services/payment-service/src/main/java/com/shop/payment/api/PaymentSearchController.java) `rebuild`
2. [SearchQueue](../../../services/payment-service/src/main/java/com/shop/payment/application/SearchQueue.java) `addAll`
3. [PaymentIndexJob](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/PaymentIndexJob.java) `copyPayments`
4. [PaymentIndexService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentIndexService.java) `copyNext`, `toDocument`
