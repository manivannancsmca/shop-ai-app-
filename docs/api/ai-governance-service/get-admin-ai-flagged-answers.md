# List the answers that customers did not like

`GET /api/admin/ai/flagged-answers`

A customer clicked "not helpful" below an answer. An admin reads it here, and marks it as
[checked](post-admin-ai-flagged-answers-id-check.md).

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [FlaggedAnswersPage.jsx](../../../frontend/src/features/admin/safety/FlaggedAnswersPage.jsx), [SafetyPage.jsx](../../../frontend/src/features/admin/safety/SafetyPage.jsx), [waitingWork.js](../../../frontend/src/features/admin/waitingWork.js) (the bell, every minute) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `q` | Words of the question or the answer, up to 200 characters. A part of a word is enough. Without it: all |
| Address | `checked` | Without it: `false`, the answers that nobody looked at yet |
| Address | `from`, `to` | The first and the last day, for example `2026-12-01`. Both can be missing |
| Address | `sort` | Only `occurredAt`. Everything else is a `400` |
| Address | `desc` | With `sort`: `true` is the newest first, `false` or missing is the oldest first |
| Address | `page` | From 0. Without it: 0 |
| Address | `size` | 1 to 100. Without it: 20 |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminSafetyController
    participant S as SafetyService
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/flagged-answers?checked=false
    C->>S: listFlaggedAnswers(text, checked, options, page, size)
    S->>S: Make one filter (SafetyFilter): not helpful, checked or not, every word, the days
    S->>D: Read one page, and count all rows
    C-->>B: 200 with the page
```

This search reads the texts with `like`. The other lists of "AI safety" use the faster `WordIndex`. Here it is not
needed, because there are only a few of these answers.

## Answer

`200 OK`, without `sort` the newest first. This list has no `hasMore`, because it counts all rows.

```json
{
  "answers": [
    {
      "id": "0c5b2f0e-7a53-4a3e-9d38-6d0f4f1f8b21",
      "occurredAt": "2026-12-27T09:15:00Z",
      "reason": "WRONG",
      "question": "How long does the delivery to a big city take?",
      "answer": "The delivery is free.",
      "checked": false
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1
}
```

`reason` is `WRONG`, `OFF_TOPIC` or `UNSAFE`. Email addresses, long numbers and order numbers are already hidden.

The rows come from the event `AnswerRated`, see [Events](../events.md). A job deletes them after 30 days.

No special errors.

## Read the code

1. [AdminSafetyController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminSafetyController.java) `flaggedAnswers`
2. [SafetyService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/SafetyService.java) `listFlaggedAnswers`
3. [SafetyFilter](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/SafetyFilter.java) `flaggedAnswers`
4. [ListOptions](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/ListOptions.java) `onTheseDays`, `toSort`
