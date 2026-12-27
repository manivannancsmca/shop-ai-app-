# Create an account

`POST /api/auth/register`

Makes a new customer account. The answer has no token and no cookie: the website calls
[POST /api/auth/login](post-auth-login.md) next. Nobody can make themselves an admin here.

| | |
|---|---|
| Who can call it | Everybody |
| Called from | [RegisterPage.jsx](../../../frontend/src/features/auth/RegisterPage.jsx), [DevLogins.jsx](../../../frontend/src/features/auth/DevLogins.jsx) (only for development) |
| Service | `identity-service` (9000), MySQL |
| Limit | 5 calls per minute (route `login`). Login, "forgot password" and the other calls with a password share this limit |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `email` | Required, a valid email address, up to 200 characters. We save it in small letters |
| Body | `password` | Required, 10 to 72 characters |
| Body | `fullName` | Required, up to 100 characters |

```json
{ "email": "test.customer@example.com", "password": "a-long-password", "fullName": "Test Customer" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AuthController
    participant S as AuthService
    participant D as MySQL (identity)
    B->>C: POST /api/auth/register
    C->>S: register(email, password, fullName)
    S->>D: Is there an account with this email?
    alt Yes
        S-->>B: 409 EMAIL_ALREADY_USED
    end
    alt The password has more than 72 bytes
        S-->>B: 409 PASSWORD_TOO_LONG
    end
    S->>S: Make a bcrypt hash of the password
    S->>D: Save the user with the role CUSTOMER and the hash
    S-->>C: User
    C-->>B: 201 with the new account
```

The database never has the password itself. `bcrypt` can only use 72 bytes, and a letter like "é" or "த" has more
than one byte. So 72 characters can be too long.

## Answer

`201 Created`:

```json
{ "id": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11", "email": "test.customer@example.com", "fullName": "Test Customer" }
```

The `id` is the customer id in all other services.

| Status | Code | When |
|---|---|---|
| 409 | `EMAIL_ALREADY_USED` | There is an account with this email |
| 409 | `PASSWORD_TOO_LONG` | The password has more than 72 bytes |
| 409 | `DATA_CONFLICT` | Two people registered the same email at the same moment |
| 503 | none | Redis does not answer. Then the gateway allows no register, because there is no limit |

This API does tell that an email has an account. [Login](post-auth-login.md) and
[forgot password](post-auth-forgot-password.md) do not tell it. Here only the limit of the gateway makes it slow
to try many emails.

## Read the code

1. [AuthController](../../../services/identity-service/src/main/java/com/shop/identity/api/AuthController.java) `register`
2. [RegisterRequest](../../../services/identity-service/src/main/java/com/shop/identity/api/RegisterRequest.java) with the rules of the fields
3. [AuthService](../../../services/identity-service/src/main/java/com/shop/identity/application/AuthService.java) `register`, `hashPassword`, `cleanEmail`
