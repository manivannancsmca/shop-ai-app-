# Get a new access token

`POST /api/auth/refresh`

An access token is valid for only 15 minutes. This call exchanges the refresh cookie for a new access token and a new
cookie. A refresh token works only once.

| | |
|---|---|
| Who can call it | Everybody with a refresh cookie. No access token is needed |
| Called from | [httpClient.js](../../../frontend/src/shared/httpClient.js), after a `401`. [AuthProvider.jsx](../../../frontend/src/features/auth/AuthProvider.jsx) uses it after a page reload |
| Service | `identity-service` (9000), MySQL |
| Limit | 120 calls per minute (route `identity`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Cookie | `refresh_token` | From the login or the last refresh. The browser sends it by itself |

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
    B->>C: POST /api/auth/refresh with the cookie
    alt No cookie
        C-->>B: 401 LOGIN_FAILED
    end
    C->>S: refresh(token)
    S->>D: Find the hash of the token and lock the row
    alt Not found
        S-->>B: 401 LOGIN_FAILED
    else First used 10 seconds ago or more
        S->>D: Delete the whole session, maybe a thief has the token
        S-->>B: 401 LOGIN_FAILED
    else Older than 7 days
        S-->>B: 401 LOGIN_FAILED
    else The customer is blocked
        S->>D: Delete the whole session
        S-->>B: 401 LOGIN_FAILED
    end
    S->>D: Mark the token as used
    S->>D: Save the hash of a new refresh token, with the same session id
    S-->>C: Both new tokens
    C-->>B: 200 with the access token, and the new cookie
```

**Why 10 seconds?** A customer who reloads the page twice can stop the first answer. Then the browser never gets the
new cookie and sends the old one again. So a used token still works for 10 seconds after its first use. Later,
it was probably stolen. Then the thief and the customer both lose the session, and the log has a line with `ALERT`.

## Answer

`200 OK`, the same as for the [login](post-auth-login.md):

```json
{ "accessToken": "eyJ...", "expiresInSeconds": 900 }
```

```
Set-Cookie: refresh_token=...; Path=/api/auth; Max-Age=604800; Expires=...; Secure; HttpOnly; SameSite=Strict
```

The 7 days start again with every refresh. So a customer who comes back within 7 days stays logged in.

| Status | Code | When |
|---|---|---|
| 401 | `LOGIN_FAILED` | No cookie, or the token is unknown, was used 10 seconds ago or more, is too old, or the customer is blocked |

The text is always "Please log in again.", so the answer does not tell the reason. A `401` does not delete the cookie.

## Read the code

1. [AuthController](../../../services/identity-service/src/main/java/com/shop/identity/api/AuthController.java) `refresh`, `answer`, `cookie`
2. [AuthService](../../../services/identity-service/src/main/java/com/shop/identity/application/AuthService.java) `refresh`, `createTokens`
3. [RefreshToken](../../../services/identity-service/src/main/java/com/shop/identity/domain/RefreshToken.java) `markUsed`, `wasUsedWithin`, `isExpired`
4. [RefreshTokenRepository](../../../services/identity-service/src/main/java/com/shop/identity/application/RefreshTokenRepository.java) `findAndLock`, `deleteSession`
5. [httpClient.js](../../../frontend/src/shared/httpClient.js) `sendWithLogin`, `refreshAccessToken`
