# Send one failed message again

`POST /api/admin/failed-messages/{id}/retry`

Sends the message to its old Kafka topic. Repair the reason first, otherwise it fails again.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [FailedMessageDetails.jsx](../../../frontend/src/features/admin/FailedMessageDetails.jsx) |
| Service | `notification-service` (8107), MySQL and Kafka |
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
    participant K as Kafka
    B->>C: POST /api/admin/failed-messages/4/retry
    C->>S: retry(id, admin)
    S->>D: Read the message
    alt No such message
        S-->>B: 404 NOT_FOUND
    else It is not OPEN any more
        S-->>B: 409 ALREADY_DONE
    end
    S->>D: Save RETRIED at once
    alt Another admin clicked at the same moment
        S-->>B: 409 ALREADY_ANSWERED
    end
    S->>K: Send the message with the same key, and wait until Kafka has it
    alt Kafka does not take it
        S->>D: Undo, the message is OPEN again
        S-->>B: 500 INTERNAL_ERROR
    end
    C-->>B: 200 with the message
```

The key is the same as before. So the message goes to the same part of the topic as the other messages of this order.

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
  "status": "RETRIED"
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no message with this id, or it was deleted after 30 days |
| 409 | `ALREADY_DONE` | The message was already sent again or ignored |
| 409 | `ALREADY_ANSWERED` | Two admins clicked at the same moment. The text of this error is about questions and does not fit here |

## After the answer

Every service that reads the topic gets the message once more, not only the one that failed. A service that already
handled it does not do the work twice. If it fails again, it comes back as a new failed message.
See [Events](../events.md).

## Read the code

1. [AdminFailedMessageController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminFailedMessageController.java) `retry`
2. [FailedMessageService](../../../services/notification-service/src/main/java/com/shop/notification/application/FailedMessageService.java) `retry`
3. [FailedMessage](../../../services/notification-service/src/main/java/com/shop/notification/domain/FailedMessage.java) `markRetried`
4. [KafkaMessageSender](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/KafkaMessageSender.java) `send`
