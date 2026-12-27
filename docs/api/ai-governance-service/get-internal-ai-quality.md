# Did the last quality test find weak areas?

`GET /internal/ai/quality`

`notification-service` asks this every minute. If the assistant got worse, the admins get an alert.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role `SERVICE` |
| Called from | [HttpStatusClient](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/HttpStatusClient.java) in `notification-service` |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | None, it does not go through the gateway |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant N as notification-service
    participant C as InternalQualityController
    participant S as TestRunService
    participant D as MySQL (ai_governance)
    N->>C: GET /internal/ai/quality
    C->>S: getNewestWeakAreas()
    S->>D: Read the newest test run
    C-->>N: 200 with the weak areas
```

## Answer

`200 OK`

```json
{ "weakAreas": "RULES,SAFETY" }
```

The text is empty if all areas are good enough, or if there was no test run yet. Only the newest run counts, so a good
run ends the alert. The runs come from [POST /api/admin/ai/test-runs](post-admin-ai-test-runs.md).

No special errors.

## Read the code

1. [InternalQualityController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/InternalQualityController.java) `quality`
2. [TestRunService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/TestRunService.java) `getNewestWeakAreas`
3. [AlertJob](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertJob.java) `checkAiQuality` in `notification-service`
