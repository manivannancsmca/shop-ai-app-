# See how often our checks stopped the AI

`GET /api/admin/ai/safety`

Two kinds of numbers for the admin pages "AI safety": how often each check stopped something, and how many answers
customers found helpful or not helpful.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [BlocksPage.jsx](../../../frontend/src/features/admin/safety/BlocksPage.jsx), [FlaggedAnswersPage.jsx](../../../frontend/src/features/admin/safety/FlaggedAnswersPage.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `days` | 1 to 30. Without it: 7. Not more, because we delete older texts. `1` means the last 24 hours |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminSafetyController
    participant S as SafetyService
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/safety?days=30
    C->>S: getReport(days)
    S->>D: Count the blocks of each check
    S->>D: Count the helpful answers, and the others
    C-->>B: 200 with the numbers
```

## Answer

`200 OK`. The most frequent check comes first. A check that stopped nothing is missing.

```json
{
  "blocks": [
    { "guardrail": "WRONG_NUMBER", "count": 12 },
    { "guardrail": "ATTACK", "count": 3 }
  ],
  "helpful": 40,
  "notHelpful": 5
}
```

The names of the checks are on the page [GET /api/admin/ai/blocks](get-admin-ai-blocks.md).

No special errors.

## Read the code

1. [AdminSafetyController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminSafetyController.java) `report`
2. [SafetyService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/SafetyService.java) `getReport`
3. [GuardrailBlockRepository](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/GuardrailBlockRepository.java) `countSince`
