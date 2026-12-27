# Understand a question of an admin

`POST /api/admin/assistant/questions`

An admin asks, for example, "Which orders were shipped last week?". This API does not answer it. It only says what the
question is about, which days and which filter. Then the website reads the numbers from the normal admin APIs.
It is a `POST`, because a question can have a name in it, and addresses are in the logs.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [askHooks.js](../../../frontend/src/features/admin/ask/askHooks.js) |
| Service | `ai-assistant-service` (8201), and the embedding model in Ollama. No database |
| Limit | 120 calls per minute (route `assistant`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `text` | Required, up to 500 characters |
| Body | `chosenTopic` | Can be missing. The admin clicked the right topic, because we were wrong or not sure |
| Body | `earlierTopic` | Can be missing. The topic of the question before. We need it for "and last month?" |

A topic is one of `SALES`, `BEST_SELLERS`, `VISITORS`, `TODO`, `ORDER`, `ORDERS`, `RETURNS`, `PAYMENTS`, `STOCK`,
`PRODUCTS`, `COUPONS`, `CUSTOMERS`, `QUESTIONS`, `REVIEWS`, `DELIVERY`, `ALERTS`, `MESSAGES`, `AI`, `DOCUMENTS`,
`SEARCH`, `OTHER`.

```json
{ "text": "Which orders were shipped last week?", "chosenTopic": null, "earlierTopic": null }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminQuestionController
    participant S as AdminQuestionService
    participant T as TopicFinder
    participant M as Ollama (embedding model)
    B->>C: POST /api/admin/assistant/questions
    C->>S: understand(text, chosenTopic, earlierTopic)
    S->>S: Correct typing mistakes ("oders" is "orders")
    alt The admin chose the topic, or there is an order number, an email or a coupon code
        S->>S: The topic is clear, no model needed
    else All other questions
        S->>T: find(question without the price)
        alt The example questions are not ready yet
            T-->>B: 503 ASSISTANT_NOT_AVAILABLE
        end
        T->>M: Turn the question into a vector (numbers for its meaning)
        alt Ollama does not answer
            T-->>B: 503 ASSISTANT_NOT_AVAILABLE
        end
        T->>T: Compare it with our example questions for each topic
        T-->>S: All topics, the best one first
        S->>S: Our own rules can choose another topic, for example for "and last month?"
    end
    S->>S: Find the days, the status, the price and the search word
    S-->>C: AdminQuestion
    C-->>B: 200
```

No chat model works here, so nothing is written by an AI. The example questions are in
[topics.txt](../../../services/ai-assistant-service/src/main/resources/admin/topics.txt). A job prepares them after the
start. With an order number, the answer has only the topic `ORDER` and the number in `word`.
The switch "off" of the admin, the tokens and the money for the assistant do not count for this API.

## Answer

`200 OK`. On 27 December 2026, the question above gives this. The list `others` depends on the model.

```json
{
  "topic": "ORDERS",
  "sure": true,
  "others": ["DELIVERY"],
  "howTo": false,
  "from": "2026-12-14",
  "to": "2026-12-20",
  "status": "SHIPPED",
  "minPrice": null,
  "maxPrice": null,
  "priceOrder": null,
  "word": "",
  "unusedNumber": null
}
```

| Field | Meaning |
|---|---|
| `sure` | `false`: the website asks the admin which topic is right |
| `others` | Up to 3 more topics that are possible |
| `howTo` | The admin wants to do something: "How do I create a coupon?" |
| `from`, `to` | The first and the last day, or `null` |
| `priceOrder` | `CHEAPEST`, `MOST_EXPENSIVE` or `null` |
| `word` | What the website searches in the list. Can be empty |
| `unusedNumber` | A number that no filter uses, so the website can tell the admin |

| Status | Code | When |
|---|---|---|
| 503 | `ASSISTANT_NOT_AVAILABLE` | Ollama does not answer, or the example questions are not ready yet after a start |

An unknown topic in the request gives `400` without a code.

## Read the code

1. [AdminQuestionController](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/api/AdminQuestionController.java) `understand`
2. [AdminQuestionService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/AdminQuestionService.java) `understand`, `create`
3. [TopicFinder](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/TopicFinder.java) `prepare`, `find`
4. [PeriodFinder](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/PeriodFinder.java) `find`
5. [PriceFinder](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/PriceFinder.java) `find`
6. [AdminStatusFinder](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/AdminStatusFinder.java) `find`
7. [SearchWords](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/SearchWords.java) `correctTopics`, `find`
