# Read the settings of the AI

`GET /api/admin/ai/settings`

The switches, limits and prices that an admin can change. There is exactly one row in the table.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminAiController
    participant S as SettingsService
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/settings
    C->>S: get()
    S->>D: Read the only row of ai_settings
    C-->>B: 200 with the settings
```

## Answer

`200 OK`

```json
{
  "assistantOn": true,
  "ordersOn": true,
  "reviewsOn": true,
  "buyingOn": true,
  "tokensPerCustomer": 100000,
  "moneyPerDay": 500.0000,
  "inputPrice": 0.0000,
  "outputPrice": 0.0000,
  "version": 0
}
```

| Field | Meaning |
|---|---|
| `assistantOn` | What the admin chose. It stays `true` when the money for today is used, but then the assistant is off too |
| `ordersOn`, `reviewsOn`, `buyingOn` | May the assistant look at orders, summarize reviews and prepare orders? |
| `tokensPerCustomer` | How many tokens one customer can use each day |
| `moneyPerDay` | In rupees, for all customers together |
| `inputPrice`, `outputPrice` | In rupees, for 1 million tokens. Our model runs on our own computer, so they start with 0 |
| `version` | Send it back with [the change](put-admin-ai-settings.md) |

No special errors.

## Read the code

1. [AdminAiController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminAiController.java) `settings`
2. [SettingsService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/SettingsService.java) `get`
3. [AiSettings](../../../services/ai-governance-service/src/main/java/com/shop/governance/domain/AiSettings.java)
