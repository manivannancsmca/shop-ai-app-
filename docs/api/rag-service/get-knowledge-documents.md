# List the help pages

`GET /api/knowledge/documents`

The names of all published help documents, for the page Help. Drafts are not in the list.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | [helpHooks.js](../../../frontend/src/features/help/helpHooks.js) |
| Service | `rag-service` (8203), MySQL |
| Limit | 120 calls per minute (route `knowledge`) |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as KnowledgeController
    participant S as DocumentService
    participant D as MySQL (knowledge)
    B->>C: GET /api/knowledge/documents
    C->>S: listPublished()
    S->>D: Read the published version of each document, sorted by title
    D-->>S: Versions
    C-->>B: 200 with ids and titles
```

The titles are from the published version. If an admin changed a title and did not publish it, customers see the old
one. It needs no Elasticsearch, so the page Help works also when the search is down.

## Answer

`200 OK`

```json
[
  { "id": 1, "title": "Delivery" },
  { "id": 3, "title": "Returns" }
]
```

No special errors.

## Read the code

1. [KnowledgeController](../../../services/rag-service/src/main/java/com/shop/rag/api/KnowledgeController.java) `list`
2. [DocumentService](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentService.java) `listPublished`
3. [DocumentVersionRepository](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentVersionRepository.java) `findPublished`
