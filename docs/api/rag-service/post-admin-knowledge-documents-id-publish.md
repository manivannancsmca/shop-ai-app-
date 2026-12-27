# Publish a help document

`POST /api/admin/knowledge/documents/{id}/publish`

Customers can now read the newest version on the page Help. Some seconds later, Ask Kadai knows it too. It is always the
newest version that goes online. You cannot publish an older one.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js), used by [EditDocument.jsx](../../../frontend/src/features/admin/EditDocument.jsx) |
| Service | `rag-service` (8203), MySQL. Later Ollama and Elasticsearch |
| Limit | 120 calls per minute (route `knowledge`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the document, a number |
| Body | `version` | Required. The newest version, so the admin publishes only a text that they saw |

```json
{ "version": 3 }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminDocumentController
    participant S as DocumentService
    participant D as MySQL (knowledge)
    B->>C: POST /api/admin/knowledge/documents/1/publish
    C->>S: publish(id, version)
    S->>D: Read the document
    alt Not there
        S-->>B: 404 NOT_FOUND
    else The version is not the newest one
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save: customers read version 3 now
    C-->>B: 200 with the document
```

## Answer

`200 OK`

```json
{ "id": 1, "title": "Delivery", "version": 3, "publishedVersion": 3, "inSearch": false }
```

`inSearch` is `false` until the job below is done.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no document with this id |
| 409 | `STALE_VERSION` | Somebody else changed the document. Load it again |

## After the answer

No event here. `IndexJob` in the same service looks every 5 seconds for documents that are not in the search yet:

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant J as IndexJob
    participant D as MySQL (knowledge)
    participant M as Ollama (embedding model)
    participant E as Elasticsearch (knowledge)
    J->>D: Which documents have another version in the search?
    J->>D: Read the published text
    J->>J: Cut it at the headings, and long parts at 2000 characters
    J->>M: Turn each part into a vector (numbers for its meaning)
    J->>E: Save the new parts, then delete the old ones
    J->>D: Save: the search has this version
```

If Ollama or Elasticsearch is down, nothing is lost. The job tries it again 5 seconds later.

## Read the code

1. [AdminDocumentController](../../../services/rag-service/src/main/java/com/shop/rag/api/AdminDocumentController.java) `publish`
2. [DocumentService](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentService.java) `publish`
3. [Document](../../../services/rag-service/src/main/java/com/shop/rag/domain/Document.java) `publish`, `markIndexed`
4. [IndexJob](../../../services/rag-service/src/main/java/com/shop/rag/application/IndexJob.java) `updateSearch`, `index`
5. [TextSplitter](../../../services/rag-service/src/main/java/com/shop/rag/application/TextSplitter.java) `splitIntoSections`, `splitLongText`
