# List the answers that were picked by chance

`GET /api/admin/ai/picked-answers`

Most customers never click "not helpful". So the assistant picks 2 of 100 answers by chance, and an admin reads them.
This shows how good the answers really are.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [PickedAnswersPage.jsx](../../../frontend/src/features/admin/safety/PickedAnswersPage.jsx), [SafetyPage.jsx](../../../frontend/src/features/admin/safety/SafetyPage.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `q` | Words of the question or the answer, up to 200 characters. A part of a word is enough. Without it: all |
| Address | `good` | `true` or `false`: the answers with this decision. Without it: the answers that nobody checked yet |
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
    participant C as AdminPickedAnswerController
    participant S as PickedAnswerService
    participant W as WordIndex
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/picked-answers?q=bread
    C->>S: list(text, good, options, page, size)
    S->>W: Find the ids of this page (MySqlSafetyFinder)
    W->>D: Search the words, then the rows with all of them
    S->>D: Read the rows with these ids
    S->>D: Count the good and the bad answers
    C-->>B: 200 with the page
```

## Answer

`200 OK`, without `sort` the newest first:

```json
{
  "answers": [
    {
      "id": "7a1f5c0e-3b52-4d0c-8c0b-2f0f1b8a9d10",
      "occurredAt": "2026-12-27T09:15:00Z",
      "question": "Do you have whole wheat bread?",
      "answer": "We have the Whole Wheat Bread. It costs ₹45.",
      "good": null
    }
  ],
  "good": 31,
  "bad": 2,
  "page": 0,
  "size": 20,
  "total": 1,
  "hasMore": false
}
```

| Field | Meaning |
|---|---|
| `answers[].good` | The decision of the admin, or `null` |
| `good`, `bad` | How many answers have this decision. The filters do not change these two numbers |
| `total`, `hasMore` | With `q`, we count only to 1000. `hasMore` is `true` if there are more |

The rows come from the event `AnswerPicked`, see [Events](../events.md). A job deletes them after 30 days, because a
text of a customer must not stay for ever.

No special errors.

## Read the code

1. [AdminPickedAnswerController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminPickedAnswerController.java) `list`
2. [PickedAnswerService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/PickedAnswerService.java) `list`
3. [MySqlSafetyFinder](../../../services/ai-governance-service/src/main/java/com/shop/governance/infrastructure/MySqlSafetyFinder.java) `findPickedAnswers`
4. [WordIndex](../../../services/ai-governance-service/src/main/java/com/shop/governance/infrastructure/WordIndex.java) `find`
