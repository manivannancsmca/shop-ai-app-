# See changed orders at once (live stream for admins)

`GET /api/admin/live-orders`

A normal HTTP answer that stays open (Server-Sent Events, SSE). The server sends the id of each order that changes, and
the order list of the admins loads again. Without the stream, the list loads again every minute.

| | |
|---|---|
| Who can call it | An admin. Every admin sees the changes of all orders |
| Called from | [useLiveOrders.js](../../../frontend/src/features/admin/useLiveOrders.js), for [AdminOrdersPage.jsx](../../../frontend/src/features/admin/AdminOrdersPage.jsx) |
| Service | `notification-service` (8107), only the memory of this service |
| Limit | 30 new connections per minute (route `live-messages`). This route has no time limit for the answer |

## Request

Nothing. The browser sends the token in the header `Authorization`, as always.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser of the admin
    participant C as AdminLiveOrderController
    participant L as LiveMessages
    participant E as OrderEventListener
    participant K as Kafka
    B->>C: GET /api/admin/live-orders
    C->>L: openForAdmin(admin in the token, when the token ends)
    alt 20 connections of this admin, or 5000 of all people
        L-->>B: 429
    end
    L->>L: Remember the connection
    L-->>B: 200 and the event "ready". The answer stays open
    par Every 20 seconds
        L-->>B: Event "still-here"
    and When something happens to an order
        K->>E: An event from order.events.v1
        E->>E: Save the message for the customer
        E->>L: OrderChanged
        L-->>B: Event "order" with the id, to each connection of an admin
    end
    L-->>B: Close the answer 1 minute after the token is too old
    B->>C: Connect again with a new token
```

- **Only the id.** The browser loads the list from `order-service`, at most every 3 seconds, and marks the changed orders
  for a moment.
- **"still-here"** shows the browser that the connection works. It works like
  [the live stream of the customers](get-notifications-stream.md).

## Answer

`200 OK` with the type `text/event-stream`. There are three events:

```text
event:ready
data:{}

event:still-here
data:{}

event:order
data:{"orderId":10007}
```

| Status | Code | When |
|---|---|---|
| 429 | none | This admin has 20 open connections, or the service has 5000. The gateway gives a 429 too, after too many new connections |

## Read the code

1. [AdminLiveOrderController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminLiveOrderController.java) `watch`
2. [LiveMessages](../../../services/notification-service/src/main/java/com/shop/notification/api/LiveMessages.java) `openForAdmin`, `show`, `sayStillHere`
3. [OrderEventListener](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/OrderEventListener.java) `onOrderEvent`
4. [useLiveOrders.js](../../../frontend/src/features/admin/useLiveOrders.js) `useLiveOrders`
