# Ask Kadai a question, and see the answer while it is written

`POST /api/ai/chats/{chatId}/messages`

The same address, checks and kinds of question as [the JSON version](post-ai-chats-chatid-messages.md). But here the
answer comes sentence by sentence, with Server-Sent Events (SSE). The customer never sees a sentence before our checks
liked it.

| | |
|---|---|
| Who can call it | A customer or a guest (without a token). The gateway lets everybody in, but the service refuses other roles, so an admin gets `403` |
| Called from | [assistantHooks.js](../../../frontend/src/features/assistant/assistantHooks.js), with `requestEvents` in [httpClient.js](../../../frontend/src/shared/httpClient.js) |
| Service | `ai-assistant-service` (8201), Redis, and the AI model in Ollama |
| Limit | 10 calls per minute (route `assistant-questions`). The gateway waits up to 120 seconds for the answer. Each customer also has a number of tokens for each day, and guests have less |

## Request

| Where | Name | Rule |
|---|---|---|
| Header | `Accept` | `text/event-stream`. The website sends `text/event-stream, application/json`, because an error is JSON |
| Header | `X-Guest-Address` | The internet address of the caller. The gateway always writes it, so a caller cannot choose it. We count the questions of a guest with it |
| Address | `chatId` | A UUID. The browser makes a random one for each new chat |
| Body | `text` | Required, up to 500 characters |

```json
{ "text": "Do you have whole wheat bread?" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AssistantController
    participant S as AssistantService
    participant R as Redis
    participant H as Other services
    participant M as Ollama (AI model)
    participant K as Kafka
    B->>C: POST with Accept: text/event-stream
    C->>S: askAndWatch calls ask(customer, chat, text, stream)
    S->>S: Is the assistant on?
    S->>R: Does the customer have tokens left?
    alt Off, or no tokens left
        S-->>B: 503 or 429, a normal JSON error
    end
    S->>S: Hide personal data, and look for a fixed answer
    alt We have a fixed answer
        S->>S: No model. Go on with the event "answer"
        S->>R: Save the question and the answer in the chat (not after an attack)
    else All other questions
        alt Two other questions are running now
            S-->>B: 429 ASSISTANT_BUSY
        end
        S->>R: Read the last 6 messages of this chat
        S->>H: Get products, reviews, orders or help texts
        opt This kind needs the model
            S->>M: Our rules, the facts and the question
            loop For each piece of text from the model
                M-->>S: Some more letters
                S->>S: Is there a new full sentence, and is all text until there fine?
                alt Yes
                    S-->>B: event text, with all sentences until now
                else No
                    S-->>B: A comment "still working". The browser ignores it
                end
            end
            opt For products, if our own search is not sure: the model asks for findProducts
                S->>H: find_products (MCP), then ask the model again
            end
            S->>R: Add the used tokens
            S->>K: AiUsageRecorded
            S->>S: Check the complete text
            opt A check found a problem
                S->>K: GuardrailTriggered
                S->>S: Use a safe sentence of our own
            end
        end
        S->>R: Save the question and the answer in the chat
    end
    S-->>C: Answer
    C->>R: Remember the answer, so the customer can rate it
    opt By chance, 2 of 100 answers
        C->>K: AnswerPicked
    end
    C-->>B: event answer, with the complete JSON
    alt Something broke before the first part
        C-->>B: 503, a normal JSON error
    else Something broke later
        C-->>B: event error. The status 200 is already sent
    end
```

What you must know:

- **The kinds of question** and all checks are in the tables of [the JSON version](post-ai-chats-chatid-messages.md).
- **The first part decides about errors.** Also the comment is a part. After it, the status stays `200`.
- **No model, no event `text`.** Then only `answer` comes. For reviews, our own sentence with the stars comes first,
  before the model starts.
- **The customer clicks "Stop".** The browser closes the connection. We see this when we write the next part. Then we
  stop the model, count the tokens (about 4 letters for one token), and send `AiUsageRecorded` with `estimated`.
  The question and the answer are not saved in the chat.
- **Ollama is off.** The question fails before the first piece, so the browser gets a normal `503`. Only if some text
  is already on the screen, it gets the event `error`.

## Answer

`200 OK` with the type `text/event-stream`. It looks like this:

```text
: still working

event: text
data: {"text":"We have the Whole Wheat Bread."}

event: answer
data: {"answerId":"0c5b2f0e-7a53-4a3e-9d38-6d0f4f1f8b21","text":"We have the Whole Wheat Bread. It costs ₹45.", ...}
```

| Event | Data | What the browser does |
|---|---|---|
| `text` | `text`: all sentences until now, not only the new one | It replaces the old text |
| `answer` | The same JSON as [the JSON version](post-ai-chats-chatid-messages.md). Always the last one | It replaces everything, also if our checks changed the text |
| `error` | `code` and `detail` | It shows the error |

The complete data of `answer`:

```json
{
  "answerId": "0c5b2f0e-7a53-4a3e-9d38-6d0f4f1f8b21",
  "text": "We have the Whole Wheat Bread. It costs ₹45.",
  "products": [
    {
      "id": 12,
      "name": "Whole Wheat Bread",
      "description": "Soft bread from whole wheat flour.",
      "brand": "Daily Bake",
      "category": "Bakery",
      "price": 45.00,
      "currency": "INR",
      "attributes": { "weight": "400 g" },
      "available": 10,
      "averageRating": 4.5,
      "reviewCount": 2
    }
  ],
  "sources": [],
  "orders": [],
  "reviews": [],
  "quoteId": null,
  "supportDraft": null,
  "comparison": [],
  "signInNeeded": false,
  "usedPercent": 6
}
```

Before the first part, these errors have a normal status:

| Status | Code | When |
|---|---|---|
| 429 | `ALLOWANCE_USED` | The customer used all tokens of today |
| 429 | `GUEST_ALLOWANCE_USED` | The tokens for guests are used for today |
| 429 | `ASSISTANT_BUSY` | Two other questions need the model or the shop at this moment |
| 503 | `ASSISTANT_OFF` | The admin switched it off, or the money for today is used |
| 503 | `ASSISTANT_NOT_AVAILABLE` | Ollama, the shop or Redis does not answer, or we have no settings yet |

The event `error` always has the code `ASSISTANT_NOT_AVAILABLE`.

## After the answer

`ai-governance-service` saves the events for the admin pages about the AI. See [Events](../events.md).

## Read the code

1. [AssistantController](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/api/AssistantController.java) `askAndWatch`, `createAnswer`
2. [AnswerStream](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/api/AnswerStream.java) `update`, `sendAnswer`, `sendError`, `hasStarted`
3. [AssistantService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/AssistantService.java) `ask`
4. [ModelService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/ModelService.java) `call`
5. [AnswerPreview](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/AnswerPreview.java) `modelWrote`
6. [UsageService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/UsageService.java) `record`
7. [eventStream.js](../../../frontend/src/shared/eventStream.js) `readEvents` on the website
