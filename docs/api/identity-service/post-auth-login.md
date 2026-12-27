# Log in

`POST /api/auth/login`

Checks the email and the password, and gives the browser two tokens. The *access token* is in the answer, the
*refresh token* is in a cookie. Customers and admins use the same address.

| | |
|---|---|
| Who can call it | Everybody |
| Called from | [AuthProvider.jsx](../../../frontend/src/features/auth/AuthProvider.jsx) |
| Service | `identity-service` (9000), MySQL |
| Limit | 5 calls per minute (route `login`): 5 at once, then one more every 12 seconds. The other calls with a password share this limit |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `email` | Required, up to 200 characters. Big or small letters make no difference |
| Body | `password` | Required, up to 200 characters |

```json
{ "email": "test.customer@example.com", "password": "a-long-password" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AuthController
    participant S as AuthService
    participant T as TokenService
    participant D as MySQL (identity)
    B->>C: POST /api/auth/login
    C->>S: login(email, password)
    S->>D: Read the user with this email
    S->>S: Compare the password with the hash. For an unknown email, use a random hash
    alt Unknown email or wrong password
        S-->>B: 401 LOGIN_FAILED
    end
    alt The password is right, but an admin blocked the customer
        S-->>B: 403 ACCOUNT_BLOCKED
    end
    S->>D: Save the hash of a new refresh token, with a new session id
    S->>T: createUserToken(user)
    T-->>S: Access token, signed with our newest key
    S-->>C: Both tokens
    C-->>B: 200 with the access token, and the cookie refresh_token
```

Two things are like this on purpose, so nobody learns who has an account:

- An unknown email and a wrong password get the same answer. It also takes the same time, because we always compare
  a hash.
- Only somebody with the right password learns that the account is blocked.

## Answer

`200 OK`:

```json
{ "accessToken": "eyJ...", "expiresInSeconds": 900 }
```

And this header (the browser stores the cookie, JavaScript cannot read it):

```
Set-Cookie: refresh_token=...; Path=/api/auth; Max-Age=604800; Expires=...; Secure; HttpOnly; SameSite=Strict
```

| | Access token | Refresh token |
|---|---|---|
| Where | In the answer. The website keeps it only in memory | In the cookie `refresh_token` |
| Valid for | 15 minutes | 7 days |
| What it is | A signed JWT with the user id (`sub`), the role (`roles`) and the audience `shop` | A random text. MySQL has only its SHA-256 hash |
| Used for | The header `Authorization: Bearer ...` of every call | Only for [POST /api/auth/refresh](post-auth-refresh.md) and [logout](post-auth-logout.md) |

Our services accept an access token for up to one more minute, because the clocks of two computers can differ.
Every login makes its own session. Logins on other devices stay as they are.

| Status | Code | When |
|---|---|---|
| 401 | `LOGIN_FAILED` | The email is unknown, or the password is wrong |
| 403 | `ACCOUNT_BLOCKED` | The password is right, but an admin blocked the customer |
| 503 | none | Redis does not answer. Then the gateway allows no login, because there is no limit for wrong passwords |

For a customer, the website calls [POST /api/cart/merge](../cart-service/post-cart-merge.md) next.

## Read the code

1. [LoginNeedsRedisFilter](../../../services/api-gateway/src/main/java/com/shop/gateway/LoginNeedsRedisFilter.java) `filter` in `api-gateway`
2. [AuthController](../../../services/identity-service/src/main/java/com/shop/identity/api/AuthController.java) `login`, `answer`, `cookie`
3. [AuthService](../../../services/identity-service/src/main/java/com/shop/identity/application/AuthService.java) `login`, `startSession`, `createTokens`
4. [TokenService](../../../services/identity-service/src/main/java/com/shop/identity/application/TokenService.java) `createUserToken`
5. [SecretToken](../../../services/identity-service/src/main/java/com/shop/identity/application/SecretToken.java) `create`, `hash`
