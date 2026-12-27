# See how much of today's questions is used

`GET /api/ai/usage/me`

Every customer has a number of tokens for each day. A token is a piece of a word, about four letters. This API says
how many percent are used, and if the assistant is on at all.

| | |
|---|---|
| Who can call it | A customer or a guest. An admin gets `403` from the service |
| Called from | [assistantHooks.js](../../../frontend/src/features/assistant/assistantHooks.js), when the page opens and after each question |
| Service | `ai-assistant-service` (8201), Redis |
| Limit | 120 calls per minute (route `assistant`) |

## Request

Nothing. The customer comes from the token. Without a token it is a guest, and we count with the header
`X-Guest-Address`. The gateway writes it.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AssistantController
    participant A as AllowanceService
    participant S as SettingsService
    participant R as Redis
    B->>C: GET /api/ai/usage/me
    C->>A: getUsedPercent(customer)
    A->>S: How many tokens may a customer use each day?
    alt We never got the settings
        S-->>B: 503 ASSISTANT_NOT_AVAILABLE
    end
    A->>R: Read the used tokens of today (the day in India)
    C->>S: Is the assistant on?
    C-->>B: 200 with both
```

`SettingsService` has the settings in memory. A job reads them every 5 seconds from
[GET /internal/ai/settings](../ai-governance-service/get-internal-ai-settings.md).

## Answer

`200 OK`

```json
{ "usedPercent": 12, "assistantOn": true }
```

`usedPercent` is never more than 100. For a guest, 100 means a fifth of the tokens of a customer, or that all guests
together used as much as 10 customers. `assistantOn` is `false` if an admin switched the assistant off, or if the money
of the shop for today is used. Then the page shows no input.

| Status | Code | When |
|---|---|---|
| 503 | `ASSISTANT_NOT_AVAILABLE` | Redis does not answer, or we never got the settings after a restart |

## Read the code

1. [AssistantController](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/api/AssistantController.java) `usage`
2. [AllowanceService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/AllowanceService.java) `getUsedPercent`
3. [SettingsService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/SettingsService.java) `get`, `readAgain`
