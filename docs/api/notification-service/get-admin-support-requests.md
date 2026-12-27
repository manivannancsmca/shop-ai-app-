# List the questions of all customers

`GET /api/admin/support-requests`

Gives one page of the questions that customers sent to our team. To search with words, use
[the search](post-admin-support-requests-search.md).

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useQuestions`, when there is no text), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (only the number of open questions, every minute) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

All of them are optional.

| Where | Name | Rule |
|---|---|---|
| Query | `status` | `OPEN` or `ANSWERED` |
| Query | `from`, `to` | Days, for example `2026-12-27`. The customer wrote on one of these days, in the time of India. Both days are included |
| Query | `sort` | `id`, `createdAt` or `status`. Without it, see below |
| Query | `desc` | Only together with `sort`. `true` turns the order around. Without it: `false` |
| Query | `page` | 0 or more. Without it: 0 |
| Query | `size` | 1 to 100. Without it: 20 |

The order without `sort`:

| `status` | First |
|---|---|
| `OPEN` | The oldest question, because this customer waits the longest |
| `ANSWERED` | The newest answer |
| not set | The newest question |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminSupportController
    participant S as SupportService
    participant D as MySQL (notifications)
    B->>C: GET /api/admin/support-requests?status=OPEN
    C->>S: listAll("", status, options, page, size)
    alt sort is not one of the three columns
        S-->>B: 400
    end
    S->>D: Read one page of questions, and count all of them
    C-->>B: 200 with the page
```

## Answer

`200 OK`. When a customer writes back, this is a new question with its own row. Its `firstId` is the id of the first
question. `followUps` is always empty here. `kadaiAnswer` is what "Ask Kadai" said before, or `null`.

```json
{
  "requests": [
    {
      "id": 12,
      "number": "S-12",
      "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "text": "Can I change the address of my order?",
      "kadaiAnswer": null,
      "status": "OPEN",
      "answer": null,
      "createdAt": "2026-12-27T12:30:00Z",
      "answeredAt": null,
      "firstId": null,
      "followUps": []
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

| Status | Code | When |
|---|---|---|
| 400 | none | `sort` has another value than the three columns |

## Read the code

1. [AdminSupportController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminSupportController.java) `list`
2. [SupportService](../../../services/notification-service/src/main/java/com/shop/notification/application/SupportService.java) `listAll`
3. [SupportRequestResponse](../../../services/notification-service/src/main/java/com/shop/notification/api/SupportRequestResponse.java) `from`
