# Make a new key for our tokens

`POST /api/admin/token-keys`

A new key signs all tokens from now on. The old one still works for at least one hour, so nobody has to log in again.
`TokenKeyJob` does the same by itself every 90 days. Use this call if you do not want to wait.

| | |
|---|---|
| Who can call it | An admin |
| Called from | Nobody in our code. The website has no page for it. An admin can use Swagger |
| Service | `identity-service` (9000), a file. The keys are not in MySQL |
| Limit | 120 calls per minute (route `customers-admin`) |

## Request

Nothing. There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant A as Admin (Swagger)
    participant C as AdminTokenKeyController
    participant K as TokenKeys
    participant F as File infra/keys/jwt-key.json
    A->>C: POST /api/admin/token-keys
    C->>K: changeKey(now)
    alt The newest key is less than one minute old
        K-->>A: 409 KEY_TOO_NEW
    end
    K->>K: Make a new RSA key pair
    K->>F: Write all keys into a second file, then rename it
    K->>K: Use the new list. The new key signs from now on
    C->>K: newest() and all()
    C-->>A: 200 with all keys
```

First the file, then the memory: so we never sign with a key that is lost after a restart.

## Answer

`200 OK` with the same list as [GET /api/admin/token-keys](get-admin-token-keys.md):

```json
[
  { "id": "5b0c1f0e-6a55-4c1b-9d0e-2f6f2a1f7c11", "createdAt": "2026-12-27T12:30:00Z", "signsNewTokens": true },
  { "id": "8d1e2a3b-1c44-4f0a-8b1d-7a6c5e4d3f22", "createdAt": "2026-10-01T08:00:00Z", "signsNewTokens": false }
]
```

| Status | Code | When |
|---|---|---|
| 409 | `KEY_TOO_NEW` | The newest key is less than one minute old. The other services need some time to read it |

## After the answer

The other services see a token with an unknown key and read
[GET /.well-known/jwks.json](get-well-known-jwks-json.md) again. `TokenKeyJob` runs every hour and removes a key that
stopped signing more than one hour ago. There is no event.

## Read the code

1. [AdminTokenKeyController](../../../services/identity-service/src/main/java/com/shop/identity/api/AdminTokenKeyController.java) `change`, `list`
2. [TokenKeys](../../../services/identity-service/src/main/java/com/shop/identity/application/TokenKeys.java) `changeKey`, `addNewKey`, `save`, `removeOldKeys`
3. [TokenKeyJob](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/TokenKeyJob.java) `changeOldKeys`
4. [JwtKeyConfig](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/JwtKeyConfig.java) `jwtEncoder`
