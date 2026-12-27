# Add up the payments of a search

`POST /api/admin/payments/search/sums`

Gives the two sums above the list on the page "Payments", for all pages of the search. It uses the same search as
[POST /api/admin/payments/search](post-admin-payments-search.md), so the list and the sums fit together.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`usePaymentSums`), shown by [PaymentSums.jsx](../../../frontend/src/features/admin/PaymentSums.jsx) |
| Service | `payment-service` (8106), Elasticsearch, or MySQL if Elasticsearch is not ready |
| Limit | 120 calls per minute (route `payments`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `text` | Required, up to 100 characters. It can be empty: then all payments count |
| Body | `status` | Optional, for example `SUCCEEDED` |
| Body | `customerId` | Optional, only the payments of this customer |
| Body | `from`, `to` | Optional days. Both are included. It is the day when the customer opened the payment page, in the time of India |
| Body | `minPrice`, `maxPrice` | Optional amounts from 0, with up to 2 decimal places. Both are included |

```json
{ "text": "", "status": null, "customerId": null, "from": "2026-12-01", "to": "2026-12-31" }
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
    B->>C: POST /api/admin/payments/search/sums
    C->>S: sum(filter)
    alt The copy is not ready, or Elasticsearch failed in the last 30 seconds
        S->>D: Add up in MySQL
    else Normal
        S->>E: Add up the fields "paid" and "refunded"
        opt Nothing found, 3 or more characters and no digit
            S->>E: Again, and accept typing mistakes in names and emails
        end
        opt Elasticsearch does not answer
            S->>D: Add up in MySQL
        end
    end
    C-->>B: 200 with the two sums
```

The sums come from the copy in Elasticsearch, so they can be about a second old. MySQL does not know the names. So it
finds nothing for a name in `text`, and the sums are 0.

## Answer

`200 OK`. `paid` is all money that arrived. `refunded` is the part of it that is already back at the customers.

```json
{ "paid": 57990.0000, "refunded": 100.0000 }
```

No special errors.

## Read the code

1. [PaymentSearchController](../../../services/payment-service/src/main/java/com/shop/payment/api/PaymentSearchController.java) `sum`
2. [PaymentSearchService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentSearchService.java) `sum`, `searchOrBackup`
3. [PaymentFinder](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentFinder.java) `sum`
4. [AdminPaymentService](../../../services/payment-service/src/main/java/com/shop/payment/application/AdminPaymentService.java) `sumPayments`
