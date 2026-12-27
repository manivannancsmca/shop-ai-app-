# Say if a picked answer is good or bad

`PUT /api/admin/ai/picked-answers/{id}/decision`

An admin read an answer from [the list](get-admin-ai-picked-answers.md) and decides. The admin can change the decision
later, for example after a wrong click.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [PickedAnswersPage.jsx](../../../frontend/src/features/admin/safety/PickedAnswersPage.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the answer from the list |
| Body | `good` | Required, `true` or `false`. A forgotten value is an error, and not "bad" |

```json
{ "good": true }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminPickedAnswerController
    participant S as PickedAnswerService
    participant D as MySQL (ai_governance)
    B->>C: PUT /api/admin/ai/picked-answers/{id}/decision
    C->>S: decide(id, good)
    S->>D: Read the answer
    alt Not there
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Save the decision
    C-->>B: 204 No Content
```

There is no version. If two admins decide at the same time, the last one wins.

## Answer

`204 No Content`, without a body.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no answer with this id. We delete them after 30 days |

## Read the code

1. [AdminPickedAnswerController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminPickedAnswerController.java) `decide`
2. [PickedAnswerService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/PickedAnswerService.java) `decide`
3. [PickedAnswer](../../../services/ai-governance-service/src/main/java/com/shop/governance/domain/PickedAnswer.java) `decide`
