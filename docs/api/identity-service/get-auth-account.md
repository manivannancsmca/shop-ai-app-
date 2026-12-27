# See my account

`GET /api/auth/account`

Gives the email and the name of the customer who is logged in. They are not in the token, because everybody who has a
token can read it.

| | |
|---|---|
| Who can call it | A customer. The gateway lets all calls to `/api/auth/` through, so `identity-service` checks the role |
| Called from | [accountHooks.js](../../../frontend/src/features/account/accountHooks.js) |
| Service | `identity-service` (9000), MySQL |
| Limit | 120 calls per minute (route `identity`) |

## Request

Nothing. The customer id comes from the token.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AuthController
    participant S as AccountService
    participant D as MySQL (identity)
    B->>C: GET /api/auth/account
    C->>S: get(customer id from the token)
    S->>D: Read the customer
    alt The account was deleted
        S-->>B: 404 NOT_FOUND
    else An admin blocked the customer
        S-->>B: 403 ACCOUNT_BLOCKED
    end
    S-->>C: Customer
    C-->>B: 200 with email and name
```

## Answer

`200 OK`:

```json
{ "email": "test.customer@example.com", "fullName": "Test Customer" }
```

| Status | Code | When |
|---|---|---|
| 403 | `ACCOUNT_BLOCKED` | An admin blocked the customer. The access token is still valid for some minutes |
| 404 | `NOT_FOUND` | The customer deleted the account, but the access token is still valid |

## Read the code

1. [SecurityConfig](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/SecurityConfig.java) `securityFilterChain`
2. [AuthController](../../../services/identity-service/src/main/java/com/shop/identity/api/AuthController.java) `account`
3. [AccountService](../../../services/identity-service/src/main/java/com/shop/identity/application/AccountService.java) `get`, `findCustomer`
