# Find the parts of the help documents that can answer a question

`GET /api/knowledge/search`

This is the search behind Ask Kadai. It finds the best parts of our published help documents, but it writes no answer.
It searches in two ways: by meaning ("give back" finds "return") and by words ("UPI").

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | [HttpKnowledgeClient](../../../services/ai-assistant-service/src/main/java/com/shop/assistant/infrastructure/HttpKnowledgeClient.java) in `ai-assistant-service`, directly and without a token. The website does not call it |
| Service | `rag-service` (8203), Ollama and Elasticsearch |
| Limit | 30 calls per minute through the gateway (route `knowledge-search`), because each search needs the AI model. None for `ai-assistant-service` |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `q` | Required, not empty, up to 1000 characters. The question |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as ai-assistant-service
    participant C as KnowledgeController
    participant S as SearchService
    participant M as Ollama (embedding model)
    participant E as Elasticsearch (knowledge)
    A->>C: GET /api/knowledge/search?q=...
    C->>S: search(question)
    S->>M: Turn the question into a vector (numbers for its meaning)
    S->>E: Which 5 parts have the most similar meaning?
    alt Even the best part is not similar enough
        S-->>A: 200 with an empty list
    end
    S->>E: Which 5 parts have the same words?
    S->>S: Make one list from both. A part that is in both lists gets more points
    C-->>A: 200 with the best 4 parts
```

There is always a "most similar" part, also for "tell me a joke". So the similarity must be 0.57 or more
(`knowledge.min-similarity` in `application.yml`). If Ollama or Elasticsearch is down, the answer is `503`.

## Answer

`200 OK`, the best part first. An empty list means: our documents say nothing about it.

```json
[
  {
    "documentId": 3,
    "version": 2,
    "title": "Returns",
    "section": "Time to return",
    "text": "You can return a product within 10 days after the delivery. After 10 days we do not take a product back."
  }
]
```

| Status | Code | When |
|---|---|---|
| 503 | `SEARCH_NOT_AVAILABLE` | Ollama or Elasticsearch does not answer |

If `q` is missing, empty or too long, the answer is `400` without a code.

## Read the code

1. [KnowledgeController](../../../services/rag-service/src/main/java/com/shop/rag/api/KnowledgeController.java) `search`
2. [SearchService](../../../services/rag-service/src/main/java/com/shop/rag/application/SearchService.java) `search`, `searchByMeaning`, `searchByWords`
3. [TextEmbedder](../../../services/rag-service/src/main/java/com/shop/rag/application/TextEmbedder.java) `embedQuestion`
4. [RankFusion](../../../services/rag-service/src/main/java/com/shop/rag/application/RankFusion.java) `fuse`
5. [ApiExceptionHandler](../../../services/rag-service/src/main/java/com/shop/rag/api/ApiExceptionHandler.java) `handleUnavailable`
