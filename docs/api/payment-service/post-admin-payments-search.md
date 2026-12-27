# Search the payments

`POST /api/admin/payments/search`

The search on the admin page "Payments". It finds order numbers, references, and also names and emails of customers.
It is a POST because the text can be a name, and addresses of calls are written into logs.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`usePayments`), for the page "Payments" and for "Ask Kadai" of the admins |
| Service | `payment-service` (8106), Elasticsearch and MySQL |
| Limit | 120 calls per minute (route `payments`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `text` | Required, up to 100 characters. It can be empty: then all payments are found |
| Body | `page` | Required, 0 or more |
| Body | `size` | Required, 1 to 100 |
| Body | `status` | Optional, for example `SUCCEEDED` or `REFUND_PENDING` |
| Body | `customerId` | Optional, only the payments of this customer |
| Body | `from`, `to` | Optional days. Both are included. It is the day when the customer opened the payment page, in the time of India |
| Body | `minPrice`, `maxPrice` | Optional amounts from 0, with up to 2 decimal places. Both are included |
| Body | `sort` | Optional: `orderId`, `startedAt`, `amount` or `status`. Without it, the best result comes first, then the newest order |
| Body | `desc` | Optional, only together with `sort`. `true`: the biggest or the newest first |

```json
{ "text": "test cust", "status": "SUCCEEDED", "customerId": null, "page": 0, "size": 20 }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as PaymentSearchController
    participant S as PaymentSearchService
    participant E as Elasticsearch
    participant D as MySQL (payments)
    B->>C: POST /api/admin/payments/search
    C->>S: search(filter, page, size)
    alt After row 10,000, with a text
        S-->>C: Empty page with hasMore = true
    else After row 10,000, without a text
        S->>D: Read the page from MySQL
    else The copy is not ready, or Elasticsearch failed in the last 30 seconds
        S->>D: Search order number and reference in MySQL
    else Normal
        S->>E: Find payments with all these words
        opt Nothing found, 3 or more characters and no digit
            S->>E: Search again and accept typing mistakes in names and emails
        end
        S->>D: Read the found payments by id
    end
    C->>D: Read the refunds of these payments
    C-->>B: 200 with the page
```

- Elasticsearch only says *which* payments. The money and the status come from MySQL, so they are never old.
- If Elasticsearch does not answer, the same call searches in MySQL. The next 30 seconds we do not ask Elasticsearch.
- We never guess a number: with a digit in the text, there is no search with typing mistakes.

## Answer

`200 OK`

```json
{
  "payments": [
    {
      "id": 7,
      "orderId": 10007,
      "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "reference": "3f1d2c4b-8a57-4e0c-b1d6-5a9e7c2f4b10",
      "amount": 100.0000,
      "currency": "INR",
      "status": "SUCCEEDED",
      "startedAt": "2026-12-27T12:31:00Z",
      "refunded": 0,
      "refunds": []
    }
  ],
  "customers": [
    { "id": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11", "email": "customer@example.com", "fullName": "Test Customer" }
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "hasMore": false,
  "similar": false,
  "simple": false
}
```

| Field | Meaning |
|---|---|
| `customers` | The names for these payments. Empty if MySQL did the search. Deleted accounts are not in it |
| `hasMore` | `true`: there are more than the 10,000 in `total` |
| `similar` | `true`: nothing has exactly these words, so these are names that look alike |
| `simple` | `true`: MySQL did the search with a text, and MySQL does not know the names |

| Status | Code | When |
|---|---|---|
| 400 | none | `sort` has another value than the four columns |

## Read the code

1. [PaymentSearchController](../../../services/payment-service/src/main/java/com/shop/payment/api/PaymentSearchController.java) `search`
2. [PaymentSearchService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentSearchService.java) `search`, `searchOrBackup`, `toResult`
3. [PaymentFinder](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentFinder.java) `find`, `canHaveTypingMistake`
4. [PaymentDocument](../../../services/payment-service/src/main/java/com/shop/payment/domain/PaymentDocument.java): what is in Elasticsearch
5. [PaymentIndexService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentIndexService.java) `copyNext`: how it comes there
