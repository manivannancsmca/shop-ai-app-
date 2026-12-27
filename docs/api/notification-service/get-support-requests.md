# List the own questions

`GET /api/support-requests`

Gives the questions of the customer who is logged in, with our answers. One entry is one conversation: what the
customer wrote later is inside the first question.

| | |
|---|---|
| Who can call it | A customer, only the own questions |
| Called from | [SupportPage.jsx](../../../frontend/src/features/support/SupportPage.jsx). It asks again every 30 seconds while a question waits |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Query | `page` | Optional, 0 or more. Without it: 0 |
| Query | `size` | Optional, 1 to 100. Without it: 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as SupportController
    participant S as SupportService
    participant D as MySQL (notifications)
    B->>C: GET /api/support-requests?page=0&size=6
    C->>S: listOwn(customer in the token, page, size)
    S->>D: Read one page of first questions, the newest first, and count all of them
    C->>S: findFollowUps(questions)
    S->>D: Read what the customer wrote later, with one query
    C-->>B: 200 with the page
```

## Answer

`200 OK`. `total` counts only the first questions. `followUps` starts with the oldest.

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
      "followUps": [
        {
          "id": 15,
          "number": "S-15",
          "customerId": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
          "text": "The new address is 1 Test Street, Chennai.",
          "kadaiAnswer": null,
          "status": "OPEN",
          "answer": null,
          "createdAt": "2026-12-27T14:00:00Z",
          "answeredAt": null,
          "firstId": 12,
          "followUps": []
        }
      ]
    }
  ],
  "page": 0,
  "size": 6,
  "total": 1
}
```

No special errors.

## Read the code

1. [SupportController](../../../services/notification-service/src/main/java/com/shop/notification/api/SupportController.java) `list`
2. [SupportService](../../../services/notification-service/src/main/java/com/shop/notification/application/SupportService.java) `listOwn`, `findFollowUps`
3. [SupportRequestPageResponse](../../../services/notification-service/src/main/java/com/shop/notification/api/SupportRequestPageResponse.java) `from`
