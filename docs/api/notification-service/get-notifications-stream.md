# Get new messages at once (live stream)

`GET /api/notifications/stream`

A normal HTTP answer that stays open (Server-Sent Events, SSE). The server sends each new message through it, so an open
page shows it at once. It is only the fast way: every message is in the database too, and nothing is lost without it.

| | |
|---|---|
| Who can call it | A customer, only the own messages |
| Called from | [LiveMessages.jsx](../../../frontend/src/features/live/LiveMessages.jsx), with [liveConnection.js](../../../frontend/src/features/live/liveConnection.js) and `watchEvents` in [httpClient.js](../../../frontend/src/shared/httpClient.js) |
| Service | `notification-service` (8107), only the memory of this service |
| Limit | 30 new connections per minute (route `live-messages`, with its own bucket). This route has no time limit for the answer |

## Request

Nothing. The browser sends the token in the header `Authorization`, as always. So the website reads the stream with
`fetch`, because the `EventSource` of the browser cannot send this header.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as NotificationController
    participant L as LiveMessages
    participant S as NotificationService or SupportService
    participant D as MySQL (notifications)
    B->>C: GET /api/notifications/stream
    C->>L: open(customer in the token, when the token ends)
    alt 20 connections of this customer, or 5000 of all people
        L-->>B: 429
    end
    L->>L: Remember the connection
    L-->>B: 200 and the event "ready". The answer stays open
    par Every 20 seconds
        L-->>B: Event "still-here"
    and When something happens for this customer
        S->>D: Save the message and the email
        S->>L: MessageSaved, after the transaction
        L-->>B: Event "message" to each connection of this customer
    end
    L-->>B: Close the answer 1 minute after the token is too old
    B->>C: Connect again with a new token
```

- **Why "still-here"?** Only when the server writes something, it notices that a page is gone. The browser needs it too:
  after 50 seconds without any event, it opens a new connection.
- **Why close it?** A customer who is blocked gets no new token, so the messages stop.
- **Many tabs:** the whole browser has only one connection. The tab that the customer looked at last takes it over.
- **After a break**, the browser waits a moment and connects again. With the next "ready" it loads orders, returns,
  messages and questions again, because it can have missed something.

## Answer

`200 OK` with the type `text/event-stream`. The header `X-Accel-Buffering: no` tells nginx to send each event at once.
There are three events for customers. The admins have
[a stream of their own](get-admin-live-orders.md):

```text
event:ready
data:{}

event:still-here
data:{}

event:message
data:{"title":"Your order KD-10007 is packed","text":"We send it soon. ...","orderId":10007}
```

The data of `message`, easier to read. `orderId` is `null` if the message is not about an order:

```json
{
  "title": "Your order KD-10007 is packed",
  "text": "We send it soon. Then you get the tracking number.",
  "orderId": 10007
}
```

| Status | Code | When |
|---|---|---|
| 429 | none | This customer has 20 open connections, or the service has 5000. The gateway gives a 429 too, after too many new connections |

## Read the code

1. [NotificationController](../../../services/notification-service/src/main/java/com/shop/notification/api/NotificationController.java) `watch`
2. [LiveMessages](../../../services/notification-service/src/main/java/com/shop/notification/api/LiveMessages.java) `open`, `show`, `sayStillHere`, `send`
3. [NotificationService](../../../services/notification-service/src/main/java/com/shop/notification/application/NotificationService.java) `saveMessage`
4. [liveConnection.js](../../../frontend/src/features/live/liveConnection.js) `connectThisTab`, `stayConnected`
5. [LiveMessages.jsx](../../../frontend/src/features/live/LiveMessages.jsx) `LiveMessages`
