# See how much the AI is used, and what it costs

`GET /api/admin/ai/usage`

The numbers for the admin page "AI assistant": answers, tokens and money, for each day, feature, model and customer.
Only answers that needed the AI model count here.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminAiPage.jsx](../../../frontend/src/features/admin/AdminAiPage.jsx), [NumberAnswers.jsx](../../../frontend/src/features/admin/ask/NumberAnswers.jsx) |
| Service | `ai-governance-service` (8204), MySQL |
| Limit | 120 calls per minute (route `ai-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `days` | 1 to 90. Without it: 7. `1` means only today. A day starts at midnight in India |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminAiController
    participant S as UsageService
    participant D as MySQL (ai_governance)
    B->>C: GET /api/admin/ai/usage?days=7
    C->>S: getReport(days)
    S->>D: Read the settings (the money for each day)
    S->>D: Add the cost of today
    S->>D: Add answers, tokens and cost by day, feature, model and customer
    S-->>C: UsageReport
    C-->>B: 200
```

The rows come from the event `AiUsageRecorded`, see [Events](../events.md). The cost is calculated when the event arrives, so
a new price does not change old rows.

## Answer

`200 OK`

```json
{
  "spentToday": 1.226000,
  "moneyPerDay": 500.0000,
  "usedPercent": 0,
  "days": [
    { "name": "2026-12-27", "answers": 40, "inputTokens": 52000, "outputTokens": 3100, "cost": 1.226000 }
  ],
  "features": [
    { "name": "PRODUCTS", "answers": 40, "inputTokens": 52000, "outputTokens": 3100, "cost": 1.226000 }
  ],
  "models": [
    { "name": "llama3.2:3b", "answers": 40, "inputTokens": 52000, "outputTokens": 3100, "cost": 1.226000 }
  ],
  "customers": [
    { "name": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11", "answers": 40, "inputTokens": 52000, "outputTokens": 3100, "cost": 1.226000 }
  ]
}
```

| Field | Meaning |
|---|---|
| `usedPercent` | How much of the money for today is used. It can be more than 100 |
| `days` | The newest day first. A day without answers is missing |
| `features` | `PRODUCTS`, `RULES`, `ORDERS` or `REVIEWS` |
| `customers` | Only the 10 customers who used the most tokens. `name` is the id of the customer |

No special errors.

## Read the code

1. [AdminAiController](../../../services/ai-governance-service/src/main/java/com/shop/governance/api/AdminAiController.java) `usage`
2. [UsageService](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/UsageService.java) `getReport`
3. [AiUsageRepository](../../../services/ai-governance-service/src/main/java/com/shop/governance/application/AiUsageRepository.java) `sumByDay`, `sumByFeature`, `sumByModel`, `sumByCustomer`
