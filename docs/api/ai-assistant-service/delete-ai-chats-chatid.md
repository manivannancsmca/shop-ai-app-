# Delete a chat with Ask Kadai

`DELETE /api/ai/chats/{chatId}`

The customer starts a new chat, and we forget the old one. Without this call, Redis deletes a chat by itself when nobody
used it for one day.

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

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AssistantController
    participant S as AssistantService
    participant R as Redis
    B->>C: DELETE /api/ai/chats/{chatId}
    C->>S: deleteChat(customer, chat)
    S->>R: Delete the messages, the last products and the answers that wait for a rating
    C-->>B: 204 No Content
```

The id of the customer is a part of each key in Redis. So nobody can delete the chat of somebody else.

## Answer

`204 No Content`, without a body. It is the same if there is no such chat.

| Status | Code | When |
|---|---|---|
| 503 | `ASSISTANT_NOT_AVAILABLE` | Redis does not answer |

After this call, the old answers cannot be rated any more. The used tokens of today stay.

## Read the code

1. [AssistantController](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/api/AssistantController.java) `deleteChat`
2. [AssistantService](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/AssistantService.java) `deleteChat`
3. [ChatRepository](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/application/ChatRepository.java) `delete`
