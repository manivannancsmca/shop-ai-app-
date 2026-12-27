# Send many failed messages again

`POST /api/admin/failed-messages/retry`

Sends all open messages of a search again, but not more than 100 with one call. The oldest message goes first,
because a service must get "order placed" before "order cancelled".

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [RetryAllButton.jsx](../../../frontend/src/features/admin/RetryAllButton.jsx) |
| Service | `notification-service` (8107), MySQL and Kafka |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Query | `q` | Optional, up to 200 characters. The same search as in [the list](get-admin-failed-messages.md). Without it, all open messages |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant M as ManyMessagesService
    participant S as FailedMessageService
    participant D as MySQL (notifications)
    participant K as Kafka
    B->>M: POST /api/admin/failed-messages/retry?q=... (through the controller)
    M->>D: Read the 100 oldest open messages of this search
    loop For each message, with its own transaction
        M->>S: retry(id, admin)
        alt Another admin was faster
            S-->>M: Do not count it, take the next one
        else Normal
            S->>D: Save RETRIED
            S->>K: Send the message to its old topic
            alt Kafka does not take it
                S->>D: Undo, the message is OPEN again
                S-->>B: 500, and we stop here
            end
        end
    end
    M-->>B: 200 with the numbers
```

If Kafka stops in the middle, the messages before that stay `RETRIED`, and all others stay `OPEN`.
So the admin can click again later.

## Answer

`200 OK`. `done` is how many messages we sent. `left` is how many were not in this call, because it takes only 100.

```json
{ "done": 100, "left": 23 }
```

No special errors. After a 500, look at the list: some messages can be sent already.

## After the answer

Every service that reads the topic gets the messages once more. If a message fails again, it comes back to the list
as a new failed message. See [Events](../events.md).

## Read the code

1. [AdminFailedMessageController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminFailedMessageController.java) `retryAll`
2. [ManyMessagesService](../../../services/notification-service/src/main/java/com/shop/notification/application/ManyMessagesService.java) `retryAll`
3. [FailedMessageService](../../../services/notification-service/src/main/java/com/shop/notification/application/FailedMessageService.java) `listOldestFirst`, `retry`
