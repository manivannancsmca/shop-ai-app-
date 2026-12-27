# Mark a flagged answer as checked

`POST /api/admin/ai/flagged-answers/{id}/check`

An admin read an answer that a customer did not like. It moves from the list "to check" to the list "checked".
There is no way back.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [FlaggedAnswersPage.jsx](../../../frontend/src/features/admin/safety/FlaggedAnswersPage.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id from [the list](get-admin-ai-flagged-answers.md) |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminSafetyController
    participant S as SafetyService
    participant D as MySQL (ai_governance)
    B->>C: POST /api/admin/ai/flagged-answers/{id}/check
    C->>S: checkAnswer(id)
    S->>D: Read the answer
    alt Not there
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Save checked = true
    C-->>B: 204 No Content
```

Two clicks give the same result, so this needs no version.

## Answer

`204 No Content`, without a body.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no answer with this id. We delete them after 30 days |

## Read the code

1. [AdminSafetyController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminSafetyController.java) `check`
2. [SafetyService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/SafetyService.java) `checkAnswer`
3. [AnswerRating](../../../services/ai-governance-service/src/main/java/com/shop/governance/domain/AnswerRating.java) `check`
