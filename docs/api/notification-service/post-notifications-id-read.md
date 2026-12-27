# Mark a message as read

`POST /api/notifications/{id}/read`

The customer clicked "Mark as read". A second call does no harm: the time of the first one stays.

| | |
|---|---|
| Who can call it | A customer, only for the own messages |
| Called from | [Messages.jsx](../../../frontend/src/features/account/Messages.jsx) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id from [the list](get-notifications.md) |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as NotificationController
    participant S as NotificationService
    participant D as MySQL (notifications)
    B->>C: POST /api/notifications/31/read
    C->>S: markRead(customer in the token, id)
    S->>D: Read the message with this id AND this customer
    alt No such message
        S-->>B: 404 NOT_FOUND
    end
    opt Not read before
        S->>D: Save the time in read_at
    end
    C-->>B: 204
```

## Answer

`204 No Content`, without a body. The website loads the list again after it.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no such message, or it belongs to somebody else |

## Read the code

1. [NotificationController](../../../services/notification-service/src/main/java/com/shop/notification/api/NotificationController.java) `markRead`
2. [NotificationService](../../../services/notification-service/src/main/java/com/shop/notification/application/NotificationService.java) `markRead`
3. [Notification](../../../services/notification-service/src/main/java/com/shop/notification/domain/Notification.java) `markRead`
