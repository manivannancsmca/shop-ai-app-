# Answer a question of a customer

`POST /api/admin/support-requests/{id}/answer`

Saves the answer of our team. The customer gets it as a message in the shop and as an email. Each question gets only
one answer, and nobody can change it later.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [AnswerQuestion.jsx](../../../frontend/src/features/admin/AnswerQuestion.jsx) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the question |
| Body | `answer` | Required, not only spaces, up to 1000 characters |

```json
{ "answer": "Yes, please tell us the new address before we send it." }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminSupportController
    participant S as SupportService
    participant D as MySQL (notifications)
    B->>C: POST /api/admin/support-requests/12/answer
    C->>S: answer(id, answer)
    S->>D: Read the question
    alt No such question
        S-->>B: 404 NOT_FOUND
    else It already has an answer
        S-->>B: 409 ALREADY_ANSWERED
    end
    S->>D: Save the answer, the message for the shop and the email, in one transaction
    alt Another admin answered at the same moment
        S-->>B: 409 ALREADY_ANSWERED
    end
    C-->>B: 200 with the question
```

## Answer

`200 OK`

```json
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
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no question with this id |
| 409 | `ALREADY_ANSWERED` | The question has an answer, perhaps from another admin at the same moment |

## After the answer

No Kafka event is sent. An open page of the customer shows the message at once, see
[the live stream](get-notifications-stream.md). `EmailJob` runs every 3 seconds: it asks `identity-service` for the
email address and sends the email. If that fails, it tries again after 1, 5 and 30 minutes.

## Read the code

1. [AdminSupportController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminSupportController.java) `answer`
2. [SupportService](../../../services/notification-service/src/main/java/com/shop/notification/application/SupportService.java) `answer`
3. [SupportRequest](../../../services/notification-service/src/main/java/com/shop/notification/domain/SupportRequest.java) `answer`, `getFirstNumber`
4. [EmailJob](../../../services/notification-service/src/main/java/com/shop/notification/application/EmailJob.java) `sendWaitingEmails`
