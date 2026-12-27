# Hide a help document from customers

`POST /api/admin/knowledge/documents/{id}/unpublish`

The document is a draft again. It disappears at once from the page Help, and some seconds later from the search of Ask
Kadai. Nothing is deleted: the admin can publish it again.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js), used by [EditDocument.jsx](../../../frontend/src/features/admin/EditDocument.jsx) |
| Service | `rag-service` (8203), MySQL. Later Elasticsearch |
| Limit | 120 calls per minute (route `knowledge`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the document, a number |
| Body | `version` | Required. The newest version, not the published one |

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
    B->>C: POST /api/admin/knowledge/documents/1/unpublish
    C->>S: unpublish(id, version)
    S->>D: Read the document
    alt Not there
        S-->>B: 404 NOT_FOUND
    else The version is not the newest one
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save: customers read no version
    C-->>B: 200 with the document
```

If the document was already hidden, the answer is also `200`.

## Answer

`200 OK`

```json
{ "id": 1, "title": "Delivery", "version": 3, "publishedVersion": null, "inSearch": false }
```

`inSearch` is `false` until the search has removed the document too.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no document with this id |
| 409 | `STALE_VERSION` | Somebody else changed the document. Load it again |

## After the answer

No event here. `IndexJob` in the same service runs every 5 seconds. It deletes all parts of the document from
Elasticsearch. Until then, Ask Kadai can still use the old text. If Elasticsearch is down, the job tries it again.

## Read the code

1. [AdminDocumentController](../../../services/rag-service/src/main/java/com/shop/rag/api/AdminDocumentController.java) `unpublish`
2. [DocumentService](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentService.java) `unpublish`
3. [Document](../../../services/rag-service/src/main/java/com/shop/rag/domain/Document.java) `unpublish`
4. [IndexJob](../../../services/rag-service/src/main/java/com/shop/rag/application/IndexJob.java) `updateSearch`
