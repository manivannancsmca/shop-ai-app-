# List all help documents for the admin

`GET /api/admin/knowledge/documents`

All help documents, also the drafts that customers cannot see. The list has no texts. It has no pages, because the shop
has only a few documents.

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [AdminDocumentsPage.jsx](../../../frontend/src/features/admin/AdminDocumentsPage.jsx), [ListAnswers.jsx](../../../frontend/src/features/admin/ask/ListAnswers.jsx) |
| Service | `rag-service` (8203), MySQL |
| Limit | 120 calls per minute (route `knowledge`) |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminDocumentController
    participant S as DocumentService
    participant D as MySQL (knowledge)
    B->>C: GET /api/admin/knowledge/documents
    C->>S: listDocuments()
    S->>D: Read all documents, sorted by title
    D-->>S: Documents, without the texts
    C-->>B: 200 with the list
```

## Answer

`200 OK`

```json
[
  { "id": 1, "title": "Delivery", "version": 3, "publishedVersion": 2, "inSearch": true },
  { "id": 5, "title": "Gift cards", "version": 1, "publishedVersion": null, "inSearch": true }
]
```

| Field | Meaning |
|---|---|
| `version` | The newest version. An admin can still work on it |
| `publishedVersion` | The version that customers read, or `null` if they see nothing |
| `inSearch` | `true`: the search knows the same version as the customers. For a draft that nobody can see, this is also `true` |

No special errors.

## Read the code

1. [AdminDocumentController](../../../services/rag-service/src/main/java/com/shop/rag/api/AdminDocumentController.java) `list`
2. [DocumentService](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentService.java) `listDocuments`
3. [DocumentSummary](../../../services/rag-service/src/main/java/com/shop/rag/api/DocumentSummary.java) `from`
