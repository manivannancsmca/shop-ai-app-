# Ignore one failed message

`POST /api/admin/failed-messages/{id}/ignore`

The admin says: nobody needs this message any more. Nothing is sent to Kafka. There is no way back: an ignored message
cannot be sent again.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [FailedMessageDetails.jsx](../../../frontend/src/features/admin/FailedMessageDetails.jsx) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id from [the list](get-admin-failed-messages.md) |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminFailedMessageController
    participant S as FailedMessageService
    participant D as MySQL (notifications)
    B->>C: POST /api/admin/failed-messages/4/ignore
    C->>S: ignore(id, admin)
    S->>D: Read the message
    alt No such message
        S-->>B: 404 NOT_FOUND
    else It is not OPEN any more
        S-->>B: 409 ALREADY_DONE
    end
    S->>D: Save IGNORED
    alt Another admin clicked at the same moment
        S-->>B: 409 ALREADY_ANSWERED
    end
    C-->>B: 200 with the message
```

## Answer

`200 OK`

```json
{
  "id": 4,
  "topic": "order.events.v1",
  "key": "10007",
  "eventType": "OrderPlaced",
  "service": "inventory-service",
  "problem": "java.lang.IllegalStateException: Example of a problem",
  "failedAt": "2026-12-27T12:30:20Z",
  "status": "IGNORED"
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no message with this id, or it was deleted after 30 days |
| 409 | `ALREADY_DONE` | The message was already sent again or ignored |
| 409 | `ALREADY_ANSWERED` | Two admins clicked at the same moment. The text of this error is about questions and does not fit here |

## Read the code

1. [AdminFailedMessageController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminFailedMessageController.java) `ignore`
2. [FailedMessageService](../../../services/notification-service/src/main/java/com/shop/notification/application/FailedMessageService.java) `ignore`
3. [FailedMessage](../../../services/notification-service/src/main/java/com/shop/notification/domain/FailedMessage.java) `ignore`
