# Say if an answer of Ask Kadai was helpful

`POST /api/ai/chats/{chatId}/answers/{answerId}/rating`

The customer clicks "helpful" or "not helpful" below an answer. The browser sends only the id of the answer. The text
comes from our Redis, so nobody can send us a text that the assistant never wrote. Each answer can be rated once.

| | |
|---|---|
| Who can call it | A customer, only for the own chats. A guest too: nobody else knows the random `chatId`. An admin gets `403` from the service |
| Called from | [assistantHooks.js](../../../frontend/src/features/assistant/assistantHooks.js) |
| Service | `ai-assistant-service` (8201), Redis |
| Limit | 120 calls per minute (route `assistant`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `chatId` | The UUID of the chat |
| Address | `answerId` | The UUID from [the answer](post-ai-chats-chatid-messages.md) |
| Body | `helpful` | Required, `true` or `false` |
| Body | `reason` | Required if `helpful` is `false`: `WRONG`, `OFF_TOPIC` or `UNSAFE`. There is no free text, because customers could write personal data |

```json
{ "helpful": false, "reason": "WRONG" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AssistantController
    participant S as RatingService
    participant R as Redis
    participant K as Kafka
    B->>C: POST .../answers/{answerId}/rating
    C->>S: rate(customer, chat, answer, helpful, reason)
    S->>R: Read the question and the answer, and delete them
    alt Not there
        S-->>B: 404 NOT_FOUND
    end
    alt Helpful
        S->>K: AnswerRated, without any text
    else Not helpful
        S->>K: AnswerRated with the reason, the question and the answer
    end
    C-->>B: 204 No Content
```

Before we send a text, we hide passwords, email addresses, long numbers and order numbers.
We never send the id of the customer.

## Answer

`204 No Content`, without a body.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | The answer was rated already, the chat was deleted or not used for one day, or it belongs to somebody else |
| 503 | `ASSISTANT_NOT_AVAILABLE` | Redis does not answer |

## After the answer

`ai-governance-service` saves the rating. The admin sees an answer that was not helpful in
[GET /api/admin/ai/flagged-answers](../ai-governance-service/get-admin-ai-flagged-answers.md).
The event goes directly to Kafka. If Kafka is down, the rating is lost, but the customer still gets `204`.
See [Events](../events.md).

## Read the code

1. [AssistantController](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/api/AssistantController.java) `rate`
2. [RatingRequest](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/api/RatingRequest.java) `isReasonGiven`
3. [RatingService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/RatingService.java) `rate`
4. [ChatRepository](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/ChatRepository.java) `takeAnswer`
5. [KafkaSafetyPublisher](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/KafkaSafetyPublisher.java) `answerWasHelpful`, `answerWasNotHelpful`, `clean`
