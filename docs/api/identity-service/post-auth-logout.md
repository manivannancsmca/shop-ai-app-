# Log out

`POST /api/auth/logout`

Ends the session of this browser and deletes the refresh cookie. Logins on other devices stay.

| | |
|---|---|
| Who can call it | Everybody, also without a login |
| Called from | [AuthProvider.jsx](../../../frontend/src/features/auth/AuthProvider.jsx) |
| Service | `identity-service` (9000), MySQL |
| Limit | 120 calls per minute (route `identity`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Cookie | `refresh_token` | Optional. Without it, there is no session to end |

There is no body.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AuthController
    participant S as AuthService
    participant D as MySQL (identity)
    B->>C: POST /api/auth/logout
    opt With a cookie
        C->>S: logout(token)
        S->>D: Find the hash of the token and lock the row
        opt Found
            S->>D: Delete all refresh tokens of this session
        end
    end
    C-->>B: 204, and the cookie is deleted
```

## Answer

`204 No Content`, without a body. The answer is the same if there was no session.

```
Set-Cookie: refresh_token=; Path=/api/auth; Max-Age=0; Expires=...; Secure; HttpOnly; SameSite=Strict
```

The access token is not stopped: it is valid until its 15 minutes are over. The website forgets it at once.

The gateway refuses a call with an old access token, also here (`401`). Then the website gets a new token first and
tries again.

No special errors.

## Read the code

1. [AuthController](../../../services/identity-service/src/main/java/com/shop/identity/api/AuthController.java) `logout`, `deleteCookie`
2. [AuthService](../../../services/identity-service/src/main/java/com/shop/identity/application/AuthService.java) `logout`
3. [RefreshTokenRepository](../../../services/identity-service/src/main/java/com/shop/identity/application/RefreshTokenRepository.java) `findAndLock`, `deleteSession`
