# Ignore many failed messages

`POST /api/admin/failed-messages/ignore`

Marks all open messages of a search as ignored, but not more than 100 with one call. Nobody can undo this. So the
website also sends how many messages the admin saw, and the server says no if the number is different now.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [IgnoreAllButton.jsx](../../../frontend/src/features/admin/IgnoreAllButton.jsx) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Query | `q` | Optional, up to 200 characters. The same search as in [the list](get-admin-failed-messages.md). Without it, all open messages |
| Query | `expected` | Required, 0 or more. How many open messages of this search the admin saw. It is the number of all of them, also if there are more than 100 |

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
    B->>M: POST /api/admin/failed-messages/ignore?q=...&expected=23 (through the controller)
    M->>D: Read the 100 oldest open messages of this search, and count all of them
    alt The number is not the expected one
        M-->>B: 409 LIST_CHANGED, nothing is ignored
    end
    loop For each message, with its own transaction
        M->>S: ignore(id, admin)
        S->>D: Save IGNORED
        Note over M,S: If another admin was faster with this one, we do not count it
    end
    M-->>B: 200 with the numbers
```

## Answer

`200 OK`. `done` is how many messages we ignored. `left` is how many were not in this call, because it takes only 100.

```json
{ "done": 23, "left": 0 }
```

| Status | Code | When |
|---|---|---|
| 409 | `LIST_CHANGED` | There are more or fewer open messages now than the admin saw |

## Read the code

1. [AdminFailedMessageController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminFailedMessageController.java) `ignoreAll`
2. [ManyMessagesService](../../../services/notification-service/src/main/java/com/shop/notification/application/ManyMessagesService.java) `ignoreAll`
3. [FailedMessageService](../../../services/notification-service/src/main/java/com/shop/notification/application/FailedMessageService.java) `listOldestFirst`, `ignore`
