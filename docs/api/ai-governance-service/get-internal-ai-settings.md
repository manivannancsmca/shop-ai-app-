# What may the assistant do now?

`GET /internal/ai/settings`

`ai-assistant-service` asks this every 5 seconds and keeps the answer in memory. So a question of a customer never waits
for this call.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role `SERVICE` |
| Called from | [HttpSettingsClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/HttpSettingsClient.java) in `ai-assistant-service` |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | None, it does not go through the gateway |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as ai-assistant-service
    participant C as InternalSettingsController
    participant S as SettingsService
    participant U as UsageService
    participant D as MySQL (ai_governance)
    A->>C: GET /internal/ai/settings
    C->>S: get()
    S->>D: Read the settings of the admin
    C->>U: getSpentToday()
    U->>D: Add the cost of today (the day in India)
    C->>C: On only if the switch is on and there is money left for today
    C-->>A: 200
```

If this call fails, the assistant goes on with the last settings that it has. If it never got any, it does not answer
customers, because maybe the admin switched it off.

## Answer

`200 OK`. The assistant gets only what it needs, so no prices and no money.

```json
{
  "assistantOn": true,
  "ordersOn": true,
  "reviewsOn": true,
  "buyingOn": true,
  "tokensPerCustomer": 100000
}
```

`assistantOn` is not only the switch of the admin. It is also `false` if the money for today is used.

No special errors.

## Read the code

1. [InternalSettingsController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/InternalSettingsController.java) `settings`
2. [AiSettings](../../../services/ai-governance-service/src/main/java/com/shop/governance/domain/AiSettings.java) `mayAnswer`
3. [SettingsService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/SettingsService.java) `readAgain` in `ai-assistant-service`
