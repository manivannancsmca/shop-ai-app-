# List the problems that the shop found

`GET /api/admin/alerts`

The shop looks for problems by itself, for example orders that are stuck. This is the list for the page "Alerts".
The API only reads. No admin can close an alert: it ends by itself when the problem is gone.

| | |
|---|---|
| Who can call it | Only an admin |
| Called from | [AdminAlertsPage.jsx](../../../frontend/src/features/admin/AdminAlertsPage.jsx), [ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx) ("Ask Kadai" of the admins), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (only the number, every minute) |
| Service | `notification-service` (8107), MySQL |
| Limit | 120 calls per minute (route `notifications`) |

## Request

All of them are optional.

| Where | Name | Rule |
|---|---|---|
| Query | `q` | Up to 200 characters. Every word must be in the title or in the text of the alert |
| Query | `open` | `true`: only problems that are still there. Without it: `false` |
| Query | `from`, `to` | Days, for example `2026-12-27`. The problem started on one of these days, in the time of India. Both days are included |
| Query | `sort` | `kind` or `startedAt`. Without it, the newest alert comes first |
| Query | `desc` | Only together with `sort`. `true` turns the order around. Without it: `false` |
| Query | `page` | 0 or more. Without it: 0 |
| Query | `size` | 1 to 100. Without it: 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminAlertController
    participant S as AlertService
    participant D as MySQL (notifications)
    B->>C: GET /api/admin/alerts?open=true
    C->>S: list(words, open, options, page, size)
    alt sort is not kind or startedAt
        S-->>B: 400
    end
    S->>D: Read one page of alerts, and count all of them
    C-->>B: 200 with the page
```

The titles are not in the database. So the code first looks which kinds of alerts have the word in their title
(`findKinds`), and then searches for these kinds.

**Where do the alerts come from?** `AlertJob` checks everything each minute and calls `report` or `end`. Only one kind
comes from an event: `PaidTooLate` of `payment-service`, see [Events](../events.md).

## Answer

`200 OK`. `endedAt` is `null` as long as the problem is there. `page` is the page of the website that helps.
The second `page` is the number of the page in this list.

```json
{
  "alerts": [
    {
      "id": 12,
      "title": "Messages between the services failed",
      "text": "Messages that a service could not handle: 2. Find the reason first, then send them again.",
      "page": "/admin/failed-messages?status=OPEN",
      "startedAt": "2026-12-27T12:30:00Z",
      "endedAt": null
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

| Status | Code | When |
|---|---|---|
| 400 | none | `sort` has another value than `kind` or `startedAt` |

## Read the code

1. [AdminAlertController](../../../services/notification-service/src/main/java/com/shop/notification/api/AdminAlertController.java) `list`
2. [AlertService](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertService.java) `list`, `report`, `end`
3. [AdminFilter](../../../services/notification-service/src/main/java/com/shop/notification/application/AdminFilter.java) `alerts`, `findKinds`
4. [AlertKind](../../../services/notification-service/src/main/java/com/shop/notification/domain/AlertKind.java): all kinds with title and page
5. [AlertJob](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertJob.java) `checkAll`
