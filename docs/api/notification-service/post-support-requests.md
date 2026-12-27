# Ask our team a question

`POST /api/support-requests`

A customer writes to our team, and a person answers. If the customer comes from "Ask Kadai", the answer of the AI is
sent too, so our team sees what was wrong.

| | |
|---|---|
| Who can call it | A customer |
| Called from | [SupportPage.jsx](../../../frontend/src/features/support/SupportPage.jsx) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `text` | Required, not only spaces, up to 1000 characters |
| Body | `kadaiAnswer` | Optional, up to 2000 characters. It comes from the browser, so do not trust it |

```json
{ "text": "Can I change the address of my order?", "kadaiAnswer": null }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as SupportController
    participant S as SupportService
    participant D as MySQL (notifications)
    B->>C: POST /api/support-requests
    C->>S: create(customer in the token, text, kadaiAnswer)
    S->>D: Count the open questions of this customer
    alt There are already 5
        S-->>B: 409 TOO_MANY_OPEN_QUESTIONS
    end
    S->>D: Save the question (OPEN)
    C-->>B: 201 with the question
```

## Answer

`201 Created`. The customer sees `number` on the page.

```json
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
```

| Status | Code | When |
|---|---|---|
| 409 | `TOO_MANY_OPEN_QUESTIONS` | The customer already has 5 questions without an answer |

## After the answer

No event is sent. The question waits in [the list of the admins](get-admin-support-requests.md) until somebody
[answers](post-admin-support-requests-id-answer.md). Two jobs help that nobody forgets it: `MorningEmailJob` writes to
the admins at 8:00 in India, and `AlertJob` makes an alert after 4 hours. `SupportCleanupJob` deletes a conversation
180 days after the last answer.

## Read the code

1. [SupportController](../../../services/notification-service/src/main/java/com/shop/notification/api/SupportController.java) `create`
2. [SupportService](../../../services/notification-service/src/main/java/com/shop/notification/application/SupportService.java) `create`, `checkOpenQuestions`
3. [MorningEmailJob](../../../services/notification-service/src/main/java/com/shop/notification/application/MorningEmailJob.java) `tellAdmins`
4. [AlertJob](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertJob.java) `checkQuestions`
