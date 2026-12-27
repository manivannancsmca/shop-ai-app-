# Search the questions of all customers

`POST /api/admin/support-requests/search`

Finds questions with words. It is a POST because the text can be a name or a mobile number, and addresses of calls
are written into logs. Without words, the website uses [the list](get-admin-support-requests.md).

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useQuestions`, when there is a text) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `text` | Required, up to 200 characters. It can be empty: then all questions are found |
| Body | `page` | Required, 0 to 100000 |
| Body | `size` | Required, 1 to 100 |
| Body | `status` | Optional, `OPEN` or `ANSWERED` |
| Body | `from`, `to` | Optional days. The customer wrote on one of these days, in the time of India. Both days are included |
| Body | `sort` | Optional: `id`, `createdAt` or `status`. Without it, the order is the same as in the list |
| Body | `desc` | Optional, only together with `sort`. `true` turns the order around |

```json
{ "text": "address S-12", "status": null, "page": 0, "size": 20 }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminSupportController
    participant S as SupportService
    participant F as AdminFilter
    participant D as MySQL (notifications)
    B->>C: POST /api/admin/support-requests/search
    C->>S: listAll(text, status, options, page, size)
    alt sort is not one of the three columns
        S-->>B: 400
    end
    S->>F: questions(text, status)
    Note over F: Every word must be in the question, in our answer or in the answer of Ask Kadai
    S->>D: Read one page of questions, and count all of them
    C-->>B: 200 with the page
```

A part of a word is enough. A word like `S-12` is a question number: it finds this question, and everything that the
customer wrote later in the same conversation.

## Answer

`200 OK`. The same format as [the list](get-admin-support-requests.md).

```json
{
  "requests": [
    {
      "id": 12,
      "number": "S-12",
      "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
      "text": "Can I change the address of my order?",
      "kadaiAnswer": null,
      "status": "ANSWERED",
      "answer": "Yes, please tell us the new address before we send it.",
      "createdAt": "2026-12-27T12:30:00Z",
      "answeredAt": "2026-12-27T13:10:00Z",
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

1. [AdminSupportController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminSupportController.java) `search`
2. [SearchSupportRequest](../../../services/notification-service/src/main/java/com/shop/notification/api/SearchSupportRequest.java) `options`
3. [SupportService](../../../services/notification-service/src/main/java/com/shop/notification/application/SupportService.java) `listAll`
4. [AdminFilter](../../../services/notification-service/src/main/java/com/shop/notification/application/AdminFilter.java) `questions`, `splitWords`
