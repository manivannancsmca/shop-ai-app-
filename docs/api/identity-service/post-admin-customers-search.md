# Find customers

`POST /api/admin/customers/search`

The customer list for admins, one page at a time. It is a POST and not a GET, because the text can be a name or an
email. Addresses of calls are written into logs, and personal data must not be there.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js), [useAdminSuggestions.js](../../../frontend/src/features/admin/useAdminSuggestions.js) |
| Service | `identity-service` (9000), MySQL |
| Limit | 120 calls per minute (route `customers-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `text` | Required, up to 200 characters. An empty text finds all customers |
| Body | `onlyBlocked` | Required, `true` or `false` |
| Body | `page` | Required, 0 to 100000. The first page is 0 |
| Body | `size` | Required, 1 to 100 |
| Body | `from`, `to` | Optional. Days when the account was made, for example `2026-12-01`. `to` is included. A day starts at midnight in India |
| Body | `sort` | Optional: `fullName`, `email` or `createdAt`. Without it, the newest account is first |
| Body | `desc` | Optional, only together with `sort`. `true` turns the order around |

```json
{ "text": "test customer", "onlyBlocked": false, "page": 0, "size": 20, "from": "2026-12-01", "sort": "fullName" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser (admin)
    participant C as AdminCustomerController
    participant S as CustomerService
    participant D as MySQL (identity)
    B->>C: POST /api/admin/customers/search
    C->>S: search(text, onlyBlocked, options, page, size)
    alt We cannot sort by this column
        S-->>B: 400
    end
    S->>D: Customers with every word of the text in the name or the email
    opt Nobody found
        S->>D: Read names with the same first letter
        S->>S: Correct typing mistakes, pirya becomes priya
        S->>D: Search again with the corrected words
    end
    S-->>C: One page, and the corrected text
    C-->>B: 200 with the customers
```

A part of a word is enough. Admins are never in this list.

## Answer

`200 OK`:

```json
{
  "customers": [
    {
      "id": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "email": "test.customer@example.com",
      "fullName": "Test Customer",
      "createdAt": "2026-12-20T09:15:00Z",
      "blockedAt": null,
      "blockReason": null,
      "version": 0
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "correctedText": null
}
```

`correctedText` has the words that we searched for instead, if there was a typing mistake. `createdAt` is `null` for
very old accounts.

| Status | Code | When |
|---|---|---|
| 400 | none | `sort` has another value than the three above |

## Read the code

1. [AdminCustomerController](../../../services/identity-service/src/main/java/com/shop/identity/api/AdminCustomerController.java) `search`
2. [SearchCustomersRequest](../../../services/identity-service/src/main/java/com/shop/identity/api/SearchCustomersRequest.java) with the rules of the fields
3. [CustomerService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerService.java) `search`, `correctTypingMistakes`
4. [CustomerFilter](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerFilter.java) `of`
5. [ListOptions](../../../services/identity-service/src/main/java/com/shop/identity/application/ListOptions.java) `onTheseDays`, `toSort`
6. [ClosestWord](../../../services/identity-service/src/main/java/com/shop/identity/application/ClosestWord.java) `find`
