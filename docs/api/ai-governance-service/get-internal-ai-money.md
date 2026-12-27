# How much of today's AI money is used?

`GET /internal/ai/money`

`notification-service` asks this every minute. The admins get an alert at 50%, 80% and 100%.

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
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant N as notification-service
    participant C as InternalMoneyController
    participant S as UsageService
    participant D as MySQL (ai_governance)
    N->>C: GET /internal/ai/money
    C->>S: getUsedPercentToday()
    S->>D: Read the settings (the money for each day)
    S->>D: Add the cost of today (the day in India)
    C-->>N: 200 with the percent
```

## Answer

`200 OK`

```json
{ "usedPercent": 55 }
```

It can be more than 100, because we know the cost only after an answer. From 100 on, the assistant is off until
midnight in India, or until an admin allows more money. See [GET /internal/ai/settings](get-internal-ai-settings.md).

No special errors.

## Read the code

1. [InternalMoneyController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/InternalMoneyController.java) `money`
2. [UsageService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/UsageService.java) `getUsedPercentToday`, `getSpentToday`
3. [AlertJob](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertJob.java) `checkAiMoney` in `notification-service`
