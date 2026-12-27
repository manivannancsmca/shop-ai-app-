# List the messages of a customer

`GET /api/notifications`

Gives the messages of the shop for the customer who is logged in, the newest first. For example "Your order KD-10007 is
packed". The customer gets the same texts as emails.

| | |
|---|---|
| Who can call it | A customer, only the own messages |
| Called from | [Messages.jsx](../../../frontend/src/features/account/Messages.jsx) on the page "Account" |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Query | `page` | Optional, 0 or more. Without it: 0 |
| Query | `size` | Optional, 1 to 100. Without it: 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as NotificationController
    participant S as NotificationService
    participant D as MySQL (notifications)
    B->>C: GET /api/notifications?size=50
    C->>S: list(customer in the token, page, size)
    S->>D: Read one page of messages, and count all of them
    C->>S: countUnread(customer)
    S->>D: Count the messages that are not read
    C-->>B: 200 with the page
```

**Where do the messages come from?** `notification-service` reads [events](../events.md) of the other services. It
writes a message and an email for each one that is interesting for the customer.
An [answer of our team](post-admin-support-requests-id-answer.md) is a message too.

## Answer

`200 OK`. `unread` counts all messages that are not read, not only the ones on this page.

```json
{
  "notifications": [
    {
      "id": 31,
      "title": "Your order KD-10007 is packed",
      "text": "We send it soon. Then you get the tracking number.",
      "createdAt": "2026-12-27T13:00:00Z",
      "read": false
    }
  ],
  "unread": 1,
  "page": 0,
  "size": 50,
  "total": 1
}
```

No special errors.

## Read the code

1. [NotificationController](../../../services/notification-service/src/main/java/com/shop/notification/api/NotificationController.java) `list`
2. [NotificationService](../../../services/notification-service/src/main/java/com/shop/notification/application/NotificationService.java) `list`, `countUnread`, `orderChanged`, `saveMessage`
