# Read one help page

`GET /api/knowledge/documents/{id}`

The published text of one help document, already cut into sections.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | [helpHooks.js](../../../frontend/src/features/help/helpHooks.js). The page Help loads all documents, for its search |
| Service | `rag-service` (8203), MySQL |
| Limit | 120 calls per minute (route `knowledge`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the document, a number |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as KnowledgeController
    participant S as DocumentService
    participant D as MySQL (knowledge)
    B->>C: GET /api/knowledge/documents/3
    C->>S: getPublished(id)
    S->>D: Read the document
    alt Not there, or not published
        S-->>B: 404 NOT_FOUND
    end
    S->>D: Read the text of the published version
    C->>C: Cut the text at the headings (TextSplitter)
    C-->>B: 200 with the sections
```

A draft gives the same `404` as a wrong id. So nobody can find out that there is a draft.

## Answer

`200 OK`. The text before the first heading has an empty `title`.

```json
{
  "id": 3,
  "title": "Returns",
  "version": 2,
  "sections": [
    { "title": "", "text": "You can send a product back if you do not like it." },
    { "title": "Time to return", "text": "You can return a product within 10 days after the delivery." }
  ]
}
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no such document, or it is not published |

## Read the code

1. [KnowledgeController](../../../services/rag-service/src/main/java/com/shop/rag/api/KnowledgeController.java) `get`
2. [DocumentService](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentService.java) `getPublished`
3. [HelpDocumentResponse](../../../services/rag-service/src/main/java/com/shop/rag/api/HelpDocumentResponse.java) `from`
4. [TextSplitter](../../../services/rag-service/src/main/java/com/shop/rag/application/TextSplitter.java) `splitIntoSections`
