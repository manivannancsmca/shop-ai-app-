# Write back after an answer of our team

`POST /api/support-requests/{id}/follow-ups`

The customer has another question about our answer. In the database this is a new open question that knows the first
one. So the lists, emails and alerts of the admins work for it too.

| | |
|---|---|
| Who can call it | A customer, only for the own questions |
| Called from | [SupportPage.jsx](../../../frontend/src/features/support/SupportPage.jsx) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the *first* question of the conversation |
| Body | `text` | Required, not only spaces, up to 1000 characters |

```json
{ "text": "The new address is 1 Test Street, Chennai." }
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
    B->>C: POST /api/support-requests/12/follow-ups
    C->>S: followUp(customer in the token, first id, text)
    S->>D: Read the first question of this customer
    alt No such first question
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Read the whole conversation
    alt The last question has no answer yet
        S-->>B: 409 WAIT_FOR_ANSWER
    end
    S->>D: Count the open questions of this customer
    alt There are already 5
        S-->>B: 409 TOO_MANY_OPEN_QUESTIONS
    end
    S->>D: Save the new question (OPEN) with first_id = 12
    C-->>B: 201 with the new question
```

## Answer

`201 Created`. It has its own `id` and `number`. The page still shows the customer the number of the first question.

```json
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
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no such question, it belongs to somebody else, or it is not the first one of the conversation |
| 409 | `WAIT_FOR_ANSWER` | Our team did not answer the last text yet |
| 409 | `TOO_MANY_OPEN_QUESTIONS` | The customer already has 5 questions without an answer |

## After the answer

No event is sent. The new question waits for our team, as with [the first question](post-support-requests.md).

## Read the code

1. [SupportController](../../../services/notification-service/src/main/java/com/shop/notification/api/SupportController.java) `followUp`
2. [SupportService](../../../services/notification-service/src/main/java/com/shop/notification/application/SupportService.java) `followUp`, `checkOpenQuestions`
3. [SupportRequest](../../../services/notification-service/src/main/java/com/shop/notification/domain/SupportRequest.java) `followUp`
