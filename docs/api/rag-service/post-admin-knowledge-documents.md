# Add a help document

`POST /api/admin/knowledge/documents`

Saves a new help document as a draft. Customers and Ask Kadai do not see it before the admin
[publishes it](post-admin-knowledge-documents-id-publish.md).

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [NewDocument.jsx](../../../frontend/src/features/admin/NewDocument.jsx) |
| Service | `rag-service` (8203), MySQL |
| Limit | 120 calls per minute (route `knowledge`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `title` | Required, up to 150 characters |
| Body | `text` | Required, up to 50,000 characters. A line with `#` at the start is a heading |

```json
{ "title": "Delivery", "text": "We deliver in all of India.\n\n## Delivery cost\nThe delivery is free." }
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
    B->>C: POST /api/admin/knowledge/documents
    C->>S: create(title, text)
    S->>D: Save the document with version 1, not published
    S->>D: Save the text as version 1, in the same transaction
    C-->>B: 201 with the document
```

Two calls make two documents, because a title can be used twice.

## Answer

`201 Created`, without the text:

```json
{ "id": 5, "title": "Delivery", "version": 1, "publishedVersion": null, "inSearch": true }
```

`inSearch` is `true` here, because there is nothing to do for the search: the draft must not be in it.

No special errors.

## Read the code

1. [AdminDocumentController](../../../services/rag-service/src/main/java/com/shop/rag/api/AdminDocumentController.java) `create`
2. [DocumentService](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentService.java) `create`
3. [DocumentVersion](../../../services/rag-service/src/main/java/com/shop/rag/domain/DocumentVersion.java)
