# Read a whole conversation with a customer

`GET /api/admin/support-requests/{id}/conversation`

A customer can write back after our answer, and each new text is a question of its own. This API gives all questions
and answers of one conversation, the oldest first. So the admin knows what was said before.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) (`useConversation`), used by [AnswerQuestion.jsx](../../../frontend/src/features/admin/AnswerQuestion.jsx). Only for a question that is not the first one |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of any question of the conversation, not only of the first one |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminSupportController
    participant S as SupportService
    participant D as MySQL (notifications)
    B->>C: GET /api/admin/support-requests/15/conversation
    C->>S: getConversation(id)
    S->>D: Read this question
    alt No such question
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Read the first question and all that belong to it
    C-->>B: 200 with the list
```

## Answer

`200 OK` with a list. `firstId` is `null` for the first question. `followUps` is always empty here.

```json
[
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
  },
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
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no question with this id |

## Read the code

1. [AdminSupportController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminSupportController.java) `getConversation`
2. [SupportService](../../../services/notification-service/src/main/java/com/shop/notification/application/SupportService.java) `getConversation`
3. [SupportRequestRepository](../../../services/notification-service/src/main/java/com/shop/notification/application/SupportRequestRepository.java) `findConversation`
