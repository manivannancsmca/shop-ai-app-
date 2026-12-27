# List the messages that a service could not handle

`GET /api/admin/failed-messages`

A service could not handle a Kafka message and gave up. Then the message comes to this list, and an admin decides:
[send it again](post-admin-failed-messages-id-retry.md) or [ignore it](post-admin-failed-messages-id-ignore.md).

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [AdminFailedMessagesPage.jsx](../../../frontend/src/features/admin/AdminFailedMessagesPage.jsx), [ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx) ("Ask Kadai" of the admins), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (only the number, every minute) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

All of them are optional.

| Where | Name | Rule |
|---|---|---|
| Query | `q` | Up to 200 characters. Every word must be in the event, the service, the problem, the topic or the key. A word like `KD-10007` finds the messages of this order |
| Query | `status` | `OPEN`, `RETRIED` or `IGNORED` |
| Query | `from`, `to` | Days, for example `2026-12-27`. The message failed on one of these days, in the time of India. Both days are included |
| Query | `sort` | `eventType`, `service`, `failedAt` or `status`. Without it, the newest comes first |
| Query | `desc` | Only together with `sort`. `true` turns the order around. Without it: `false` |
| Query | `page` | 0 or more. Without it: 0 |
| Query | `size` | 1 to 100. Without it: 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminFailedMessageController
    participant S as FailedMessageService
    participant D as MySQL (notifications)
    B->>C: GET /api/admin/failed-messages?status=OPEN
    C->>S: list(words, status, options, page, size)
    alt sort is not one of the four columns
        S-->>B: 400
    end
    S->>D: Read one page of messages, and count all of them
    C-->>B: 200 with the page
```

**How does a message come here?** The service moves it to a topic with `-dlt` at the end, see [Events](../events.md).
`FailedMessageListener` reads these topics and saves each message. After 30 days, a job deletes it.

## Answer

`200 OK`. `key` is for example the order id. The content of the message is not in the answer, because it can have texts
of customers.

```json
{
  "messages": [
    {
      "id": 4,
      "topic": "order.events.v1",
      "key": "10007",
      "eventType": "OrderPlaced",
      "service": "inventory-service",
      "problem": "java.lang.IllegalStateException: Example of a problem",
      "failedAt": "2026-12-27T12:30:20Z",
      "status": "OPEN"
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

| Status | Code | When |
|---|---|---|
| 400 | none | `sort` has another value than the four columns |

## Read the code

1. [AdminFailedMessageController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminFailedMessageController.java) `list`
2. [FailedMessageService](../../../services/notification-service/src/main/java/com/shop/notification/application/FailedMessageService.java) `list`
3. [AdminFilter](../../../services/notification-service/src/main/java/com/shop/notification/application/AdminFilter.java) `failedMessages`
4. [FailedMessageListener](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/FailedMessageListener.java) `onFailedMessage`
