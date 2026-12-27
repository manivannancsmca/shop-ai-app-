# Open one help document to edit it

`GET /api/admin/knowledge/documents/{id}`

Gives the admin the newest text, also if it is not published. Customers get the published text from
[GET /api/knowledge/documents/{id}](get-knowledge-documents-id.md).

| | |
|---|---|
| Who can call it | Only admins |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js). After "publish", the page asks every 2 seconds until `inSearch` is `true` |
| Service | `rag-service` (8203), MySQL |
| Limit | 120 calls per minute (route `knowledge`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the document, a number |

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AdminDocumentController
    participant S as DocumentService
    participant D as MySQL (knowledge)
    B->>C: GET /api/admin/knowledge/documents/1
    C->>S: getDocument(id)
    S->>D: Read the document
    alt Not there
        S-->>B: 404 NOT_FOUND
    end
    C->>S: getLatestText(document)
    S->>D: Read the text of the newest version
    C-->>B: 200 with the document and the text
```

## Answer

`200 OK`

```json
{
  "document": { "id": 1, "title": "Delivery", "version": 3, "publishedVersion": 2, "inSearch": true },
  "text": "We deliver in all of India.\n\n## Delivery cost\nThe delivery is free."
}
```

A line with `#` at the start is a heading. `version` is important: every change must send it back, so two admins cannot
overwrite each other.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no document with this id |

## Read the code

1. [AdminDocumentController](../../../services/rag-service/src/main/java/com/shop/rag/api/AdminDocumentController.java) `get`
2. [DocumentService](../../../services/rag-service/src/main/java/com/shop/rag/application/DocumentService.java) `getDocument`, `getLatestText`
