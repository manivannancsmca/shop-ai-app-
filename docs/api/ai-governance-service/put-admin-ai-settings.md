# Change the settings of the AI

`PUT /api/admin/ai/settings`

Switches the assistant or a part of it on and off, and changes the limits and prices. The form always sends all
settings together.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js), used by [AiSettings.jsx](../../../frontend/src/features/admin/AiSettings.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

All fields are required. A forgotten switch is an error, and not "off".

| Where | Name | Rule |
|---|---|---|
| Body | `assistantOn`, `ordersOn`, `reviewsOn`, `buyingOn` | `true` or `false` |
| Body | `tokensPerCustomer` | 1,000 to 10,000,000 |
| Body | `moneyPerDay` | 1 to 1,000,000 rupees, up to 2 digits after the point |
| Body | `inputPrice`, `outputPrice` | 0 to 1,000,000 rupees for 1 million tokens, up to 2 digits after the point |
| Body | `version` | The version from [the settings](get-admin-ai-settings.md) that the admin saw |

```json
{
  "assistantOn": true,
  "ordersOn": true,
  "reviewsOn": false,
  "buyingOn": true,
  "tokensPerCustomer": 50000,
  "moneyPerDay": 500,
  "inputPrice": 20,
  "outputPrice": 60,
  "version": 0
}
```

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminAiController
    participant S as SettingsService
    participant D as MySQL (ai_governance)
    B->>C: PUT /api/admin/ai/settings
    C->>S: change(settings, id of the admin)
    S->>D: Read the settings
    alt The version is old
        S-->>B: 409 STALE_VERSION
    end
    S->>S: Write the id of the admin and the change to the log
    S->>D: Save, with the next version
    alt Another admin saved at the same moment
        S-->>B: 409 STALE_VERSION
    end
    C-->>B: 200 with the new settings
```

## Answer

`200 OK`, with the new `version`:

```json
{
  "assistantOn": true,
  "ordersOn": true,
  "reviewsOn": false,
  "buyingOn": true,
  "tokensPerCustomer": 50000,
  "moneyPerDay": 500,
  "inputPrice": 20,
  "outputPrice": 60,
  "version": 1
}
```

| Status | Code | When |
|---|---|---|
| 409 | `STALE_VERSION` | Somebody else changed the settings. Load them again |

## After the answer

No event here. `ai-assistant-service` asks every 5 seconds with
[GET /internal/ai/settings](get-internal-ai-settings.md), so the change works after some seconds.
New prices count only for new answers.

## Read the code

1. [AdminAiController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminAiController.java) `changeSettings`
2. [SettingsRequest](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/SettingsRequest.java)
3. [SettingsService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/SettingsService.java) `change`
4. [AiSettings](../../../services/ai-governance-service/src/main/java/com/shop/governance/domain/AiSettings.java) `changeSwitches`, `changeLimits`, `changePrices`
