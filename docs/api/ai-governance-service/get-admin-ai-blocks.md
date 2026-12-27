# List what our checks stopped

`GET /api/admin/ai/blocks`

Questions and answers that a check of the assistant stopped. The customer never saw these answers. The list says nothing
about who the customer was.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [BlocksPage.jsx](../../../frontend/src/features/admin/safety/BlocksPage.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `q` | Words of the question or the answer, up to 200 characters. A part of a word is enough. Without it: all |
| Address | `guardrail` | The name of a check, for example `WRONG_NUMBER`. Without it: all. An unknown name gives an empty list |
| Address | `from`, `to` | The first and the last day, for example `2026-12-01`. Both can be missing |
| Address | `sort` | Only `occurredAt`. Everything else is a `400` |
| Address | `desc` | With `sort`: `true` is the newest first, `false` or missing is the oldest first |
| Address | `page` | From 0. Without it: 0 |
| Address | `size` | 1 to 100. Without it: 20 |

The checks are `PERSONAL_DATA`, `ATTACK`, `WRONG_NUMBER`, `INVENTED_RULE`, `DENIED_PRODUCT`, `UNKNOWN_PRODUCT`,
`WRONG_SUMMARY` and `NOT_FINISHED`. What they mean is on the page of
[the question](../ai-assistant-service/post-ai-chats-chatid-messages.md).

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminSafetyController
    participant S as SafetyService
    participant W as WordIndex
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/blocks?guardrail=WRONG_NUMBER
    C->>S: listBlocks(text, guardrail, options, page, size)
    S->>W: Find the ids of this page (MySqlSafetyFinder)
    W->>D: Search the words, then the rows with all of them
    S->>D: Read the rows with these ids
    C-->>B: 200 with the page
```

## Answer

`200 OK`, without `sort` the newest first:

```json
{
  "blocks": [
    {
      "id": "2d0c9f7e-51f4-4c53-9f8e-0a8e5a1c7b33",
      "occurredAt": "2026-12-27T09:15:00Z",
      "guardrail": "WRONG_NUMBER",
      "question": "Which bread is the best?",
      "blockedAnswer": "The Whole Wheat Bread costs only ₹10."
    }
  ],
  "page": 0,
  "size": 20,
  "total": 1,
  "hasMore": false
}
```

`question` and `blockedAnswer` can be empty. For `PERSONAL_DATA` both are always empty. Email addresses, long numbers
and order numbers are already hidden. With `q`, we count only to 1000, and `hasMore` is `true` if there are more.

The rows come from the event `GuardrailTriggered`, see [Events](../events.md). A job deletes them after 30 days.

No special errors.

## Read the code

1. [AdminSafetyController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminSafetyController.java) `blocks`
2. [SafetyService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/SafetyService.java) `listBlocks`
3. [MySqlSafetyFinder](../../../services/ai-governance-service/src/main/java/com/shop/governance/infrastructure/MySqlSafetyFinder.java) `findBlocks`
4. [WordIndex](../../../services/ai-governance-service/src/main/java/com/shop/governance/infrastructure/WordIndex.java) `find`
