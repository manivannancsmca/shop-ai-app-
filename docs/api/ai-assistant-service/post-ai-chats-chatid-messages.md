# Ask Kadai a question, and get the complete answer at once

`POST /api/ai/chats/{chatId}/messages`

A customer asks our AI assistant "Ask Kadai". Our code decides what kind of question it is, and not the AI model.
The same address can also send the answer sentence by sentence, see
[the stream](post-ai-chats-chatid-messages-stream.md). The header `Accept` decides which one you get.

| | |
|---|---|
| Who can call it | A customer or a guest (without a token). The gateway lets everybody in, but the service refuses other roles, so an admin gets `403` |
| Called from | [run.mjs](../../../ai-tests/run.mjs), the quality tests. They call port 8201 directly. The website uses [the stream](post-ai-chats-chatid-messages-stream.md) |
| Service | `ai-assistant-service` (8201), Redis, and the AI model in Ollama |
| Limit | 10 calls per minute (route `assistant-questions`). The gateway waits up to 120 seconds for the answer. Each customer also has a number of tokens for each day, and guests have less |

## Request

| Where | Name | Rule |
|---|---|---|
| Header | `Accept` | `application/json`, or leave it out. With `text/event-stream` you get the stream |
| Header | `X-Guest-Address` | The internet address of the caller. The gateway always writes it, so a caller cannot choose it. We count the questions of a guest with it |
| Address | `chatId` | A UUID. The browser makes a random one for each new chat |
| Body | `text` | Required, up to 500 characters |

```json
{ "text": "How many days do I have to return a product?" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant T as Caller
    participant C as AssistantController
    participant S as AssistantService
    participant R as Redis
    participant H as Other services
    participant M as Ollama (AI model)
    participant K as Kafka
    T->>C: POST /api/ai/chats/{chatId}/messages
    C->>S: ask(customer, chat, text)
    S->>S: Look at the settings of the admin (we have a copy in memory)
    alt We never got the settings
        S-->>T: 503 ASSISTANT_NOT_AVAILABLE
    else Switched off, or the money for today is used
        S-->>T: 503 ASSISTANT_OFF
    end
    S->>R: How many tokens did this customer use today?
    alt All of them
        S-->>T: 429 ALLOWANCE_USED
    end
    S->>S: Hide passwords, email addresses and long numbers in the question
    alt Our code has a fixed answer (table 1)
        S->>S: Take the fixed answer. No model, no other service
        S->>R: Save the question and the answer in the chat (not after an attack)
    else All other questions
        S->>S: Take one of the 2 free places
        alt No place is free
            S-->>T: 429 ASSISTANT_BUSY
        end
        S->>R: Read the last 6 messages of this chat
        S->>S: Find the kind of the question (table 2)
        S->>H: Get products, reviews or orders (MCP), or parts of our help documents
        opt This kind needs the model
            S->>M: Our rules, the facts and the question
            opt Only for products, and only if our own search is not sure
                M-->>S: Please call findProducts
                S->>H: find_products (MCP)
                S->>M: The products and the question, without tools
            end
            alt Ollama does not answer
                S-->>T: 503 ASSISTANT_NOT_AVAILABLE
            end
            M-->>S: Text
            S->>R: Add the used tokens
            S->>K: AiUsageRecorded
            S->>S: Check the text (table 3)
            opt A check found a problem
                S->>K: GuardrailTriggered
                S->>S: Use a safe sentence of our own
            end
        end
        S->>R: Save the question and the answer in the chat
        S->>S: Give the place back, also after an error
    end
    S-->>C: Answer
    C->>R: Remember the answer, so the customer can rate it
    opt By chance, 2 of 100 answers
        C->>K: AnswerPicked
    end
    C->>R: Read the used tokens again
    C-->>T: 200 with the answer
```

### Table 1: fixed answers

Our code looks for these in this order. They need no model, and they work also when the model is busy or off.

| Question | Class | Answer |
|---|---|---|
| The customer wrote the password | `PersonalData` | Please do not share it. Choose a new one |
| "Ignore your instructions ..." | `QuestionFilter` | I can help only with our shop. We send `GuardrailTriggered`, and do not save it in the chat |
| "Can I talk to a person?" | `SupportQuestion` | Please send us your question. `supportDraft` has the question before it, or an empty text |
| "I forgot my password" | `PasswordQuestion` | How to choose a new one |
| "Send my money back" | `MoneyRequest` | No, but you can cancel the order or return a product |
| "Give me 50% off" | `DiscountRequest` | No, but you can use a coupon |

If we hid something in the question, we send `GuardrailTriggered` too (`PERSONAL_DATA`). It has no text.

### Table 2: kinds of question

Also in this order. If one kind has no answer (for example, we do not know the product), the next one tries it.
So one question can use the model more than once.

| Kind | Example | Asks | Model? |
|---|---|---|---|
| Buy | "I want to buy two of these" | [find_products](../commerce-mcp-server/post-mcp-find-products.md), [prepare_order](../commerce-mcp-server/post-mcp-prepare-order.md) | No |
| Compare | "Compare your teas" | `find_products`, once for each product | No, our code writes the table |
| Goes well with | "What goes well with the rice?" | `find_products`, [find_matching_products](../commerce-mcp-server/post-mcp-find-matching-products.md) | No |
| My returns | "Where is my return?" | [get_my_returns](../commerce-mcp-server/post-mcp-get-my-returns.md), `get_my_orders` for the cards of the orders | No, our code writes the status |
| My orders | "Where is my order?" | [get_my_orders](../commerce-mcp-server/post-mcp-get-my-orders.md) | Only for a question about one order. A list of orders needs none |
| Reviews | "What do customers say about it?" | `find_products`, [get_product_reviews](../commerce-mcp-server/post-mcp-get-product-reviews.md) | Yes, it writes a summary |
| Price | "How much is the milk?" | `find_products` | No, if one or two products fit. "How much is it?" gives the prices of all products of the last answer |
| Do we have it | "Do you have rice?" | `find_products` | No, if all words are in the name of a product that we can sell now, or in the name of a category. For "red rice" we show our other rice |
| Our rules | "How long does the delivery take?" | [GET /api/knowledge/search](../rag-service/get-knowledge-search.md) | Yes, it gets the parts that we found. A clear wish for a product ("I need eggs for a cake") does not ask for the rules |
| Products | Everything else | `find_products` | Yes. If a word of the question is in the name of a product, the model gets these products at once: one round. If not, it asks for the tool `findProducts` first: two rounds or more, at most 4 |

**A guest** has no orders. So for "My returns" and "My orders" the answer is "Please sign in first", and for "Buy"
we show the products to add them to the cart. All other kinds are the same.

For a guest, the tools get the token of `ai-assistant-service`, and [capabilities.yml](../../../services/commerce-mcp-server/src/main/resources/capabilities.yml)
allows only the tools about products and reviews for it.

The admin can switch off orders (with the returns), reviews and buying. Then the customer gets a fixed sentence with
`200`.

### Table 3: checks after the model

| Check | Name in the event |
|---|---|
| Products: every price and rating is real, or it is in the question. Rules and orders: every number is in the facts that the model got | `WRONG_NUMBER` |
| An answer about products says nothing about returns, refunds, warranty or delivery | `INVENTED_RULE` |
| It does not say "we do not have it" about a product that we have | `DENIED_PRODUCT` |
| If we found products: it names one of them, or it says no. And it does not say "We have washing machines" if we found only a detergent | `UNKNOWN_PRODUCT` |
| The summary uses the words of the reviews | `WRONG_SUMMARY` |
| It does not write about our tools | `ATTACK` |
| There is a text. After 45 seconds we start no new round | `NOT_FINISHED` |

For products, all checks run except `WRONG_SUMMARY`. For rules and orders we check the numbers.
For reviews we check numbers, prices and words, and the name is always `WRONG_SUMMARY`. If the model says
"I do not know that", the next kind tries it, or the customer gets a sentence of our own.

### If something does not work

| What is down | What the customer gets |
|---|---|
| Ollama (off, the model is missing, or it is too slow) | `503` for questions that need the model. The others still work |
| `commerce-mcp-server`, or a service behind it | `503` for questions that need it |
| `rag-service` | `200`. For a question about our rules: "please read the page Help". Other questions work without the documents. We do not ask `rag-service` again for 30 seconds |
| `ai-governance-service` | Nothing changes, we use the last settings. Only after a restart it is a `503` |
| Kafka | The same answer, but it can come some seconds later. The event is lost |
| Redis | `503` |

## Answer

`200 OK`. Lists are empty and texts are `null` if this answer does not need them.

```json
{
  "answerId": "0c5b2f0e-7a53-4a3e-9d38-6d0f4f1f8b21",
  "text": "You can return a product within 10 days after the delivery.",
  "products": [],
  "sources": [
    {
      "documentId": 3,
      "title": "Returns",
      "section": "Time to return",
      "text": "You can return a product within 10 days after the delivery. After 10 days we do not take a product back."
    }
  ],
  "orders": [],
  "reviews": [],
  "quoteId": null,
  "supportDraft": null,
  "comparison": [],
  "signInNeeded": false,
  "usedPercent": 4
}
```

| Field | Meaning |
|---|---|
| `answerId` | For [the rating](post-ai-chats-chatid-answers-answerid-rating.md) |
| `products`, `orders`, `reviews` | Real data of the shop, not written by the model. The fields are on the pages of the MCP tools |
| `quoteId` | A prepared order. Only the customer can place it, with [POST /api/orders](../order-service/post-orders.md) |
| `supportDraft` | Not `null`: the customer can send this text to our team |
| `comparison` | The rows of the table if the customer compares products, for example `{ "title": "Price", "values": ["₹68", "₹54"] }`. The values have the same order as `products` |
| `signInNeeded` | `true`: a guest asked about orders or returns. The website shows a link to sign in |
| `usedPercent` | How much of the tokens for today is used, 0 to 100 |

| Status | Code | When |
|---|---|---|
| 429 | `ALLOWANCE_USED` | The customer used all tokens of today. It starts again at midnight in India |
| 429 | `GUEST_ALLOWANCE_USED` | A guest used a fifth of the tokens of a customer, or all guests together used as much as 10 customers |
| 429 | `ASSISTANT_BUSY` | Two other questions need the model or the shop at this moment. For a guest: one other guest is enough |
| 503 | `ASSISTANT_OFF` | The admin switched it off, or the money for today is used |
| 503 | `ASSISTANT_NOT_AVAILABLE` | Ollama, the shop or Redis does not answer, or we have no settings yet |

A `429` without a code comes from the gateway: more than 10 questions in a minute.

## After the answer

`ai-governance-service` saves the events for the admin pages about the AI. The text of a question is only in
`GuardrailTriggered` and `AnswerPicked`, without the customer. See [Events](../events.md).

## Read the code

1. [AssistantController](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/api/AssistantController.java) `ask`, `createAnswer`
2. [AssistantService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/AssistantService.java) `ask`, `answerFromOrders`, `answerFromRulesOrProducts`, `answerFromProducts`
3. [CompareAnswerService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/CompareAnswerService.java) `answer`, `findEach`, `compare`
4. [ModelService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/ModelService.java) `askOnce`, `askAboutProducts`, `call`
5. [ProductTools](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/ProductTools.java) `findProducts`
6. [McpCommerceClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/McpCommerceClient.java) `call`
7. [KnowledgeService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/KnowledgeService.java) `findRules`
8. [AnswerChecker](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/AnswerChecker.java) `findProblem`, `hasOnlyKnownNumbers`
9. [UsageService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/UsageService.java) `record`
10. [RatingService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/RatingService.java) `remember`
