# Change the text of a help document

`PUT /api/admin/knowledge/documents/{id}`

Saves a new version. We never change an old version, so we always know what customers could read. Customers still see
the published version, until the admin [publishes](post-admin-knowledge-documents-id-publish.md) the new one.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js), used by [EditDocument.jsx](../../../frontend/src/features/admin/EditDocument.jsx) |
| Service | `rag-service` (8203), MySQL |
| Limit | 120 calls per minute (route `knowledge`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the document, a number |
| Body | `version` | Required. The version that the admin saw |
| Body | `title` | Required, up to 150 characters |
| Body | `text` | Required, up to 50,000 characters. Always the complete text |

```json
{ "version": 2, "title": "Delivery", "text": "We deliver in all of India.\n\n## Delivery cost\nThe delivery is free." }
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
    B->>C: PUT /api/admin/knowledge/documents/1
    C->>S: change(id, version, title, text)
    S->>D: Read the document
    alt Not there
        S-->>B: 404 NOT_FOUND
    else The version is not the newest one
        S-->>B: 409 STALE_VERSION
    end
    S->>D: Save the text as a new version
    S->>D: Save the new version number and the title
    alt Another admin saved at the same moment
        D-->>S: This version number is already there (unique key)
        S-->>B: 500 INTERNAL_ERROR, and nothing is saved
    end
    C-->>B: 200 with the document
```

## Answer

`200 OK`, with the new `version`. Send this one with the next change.

```json
{ "id": 1, "title": "Delivery", "version": 3, "publishedVersion": 2, "inSearch": true }
```

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no document with this id |
| 409 | `STALE_VERSION` | Somebody else changed the document. Load it again |
| 500 | `INTERNAL_ERROR` | Two admins saved at exactly the same moment. The second one gets this |

## Read the code

1. [AdminDocumentController](../../../services/rag-service/src/main/java/com/shop/rag/api/AdminDocumentController.java) `change`
2. [DocumentService](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentService.java) `change`
3. [Document](../../../services/rag-service/src/main/java/com/shop/rag/domain/Document.java) `addVersion`, `checkIsLatest`
