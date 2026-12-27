# See the keys for our tokens

`GET /api/admin/token-keys`

`identity-service` signs every token with a private key. This list shows which keys there are and which one signs now.
It has only the name and the date of a key, never the key itself.

| | |
|---|---|
| Who can call it | An admin |
| Called from | Nobody in our code. The website has no page for it. An admin can use Swagger |
| Service | `identity-service` (9000), a file. The keys are not in MySQL |
| Limit | 120 calls per minute (route `customers-admin`) |

## Request

Nothing.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant A as Admin (Swagger)
    participant C as AdminTokenKeyController
    participant K as TokenKeys
    A->>C: GET /api/admin/token-keys
    C->>K: newest() and all()
    Note over K: The keys are in the memory. The file infra/keys/jwt-key.json is read only at the start
    K-->>C: Keys, the newest one first
    C-->>A: 200 with name and date of each key
```

## Answer

`200 OK`, the newest key first:

```json
[
  { "id": "5b0c1f0e-6a55-4c1b-9d0e-2f6f2a1f7c11", "createdAt": "2026-12-27T12:30:00Z", "signsNewTokens": true },
  { "id": "8d1e2a3b-1c44-4f0a-8b1d-7a6c5e4d3f22", "createdAt": "2026-10-01T08:00:00Z", "signsNewTokens": false }
]
```

`id` is the same as `kid` in [GET /.well-known/jwks.json](get-well-known-jwks-json.md). Most of the time there is only
one key. A second one is there for some time after a change, see [POST /api/admin/token-keys](post-admin-token-keys.md).

No special errors.

## Read the code

1. [AdminTokenKeyController](../../../services/identity-service/src/main/java/com/shop/identity/api/AdminTokenKeyController.java) `list`
2. [TokenKeys](../../../services/identity-service/src/main/java/com/shop/identity/application/TokenKeys.java) `newest`, `all`, `createdAt`
