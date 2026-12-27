# Change my password

`POST /api/auth/change-password`

The customer knows the old password and wants a new one. All logins end, but this browser gets new tokens and stays
logged in. For a forgotten password, see [POST /api/auth/forgot-password](post-auth-forgot-password.md).

| | |
|---|---|
| Who can call it | A customer. The gateway lets all calls to `/api/auth/` through, so `identity-service` checks the role |
| Called from | [AuthProvider.jsx](../../../frontend/src/features/auth/AuthProvider.jsx) |
| Service | `identity-service` (9000), MySQL |
| Limit | 5 calls per minute (route `login`). The other calls with a password share this limit |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `currentPassword` | Required, up to 200 characters |
| Body | `newPassword` | Required, 10 to 72 characters |

```json
{ "currentPassword": "a-long-password", "newPassword": "another-long-password" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AuthController
    participant S as AccountService
    participant A as AuthService
    participant D as MySQL (identity)
    B->>C: POST /api/auth/change-password
    C->>S: changePassword(customer, old, new)
    S->>D: Read the customer
    alt Deleted or blocked
        S-->>B: 404 NOT_FOUND or 403 ACCOUNT_BLOCKED
    end
    alt The old password is wrong
        S-->>B: 409 WRONG_PASSWORD
    else The new password is the old one
        S-->>B: 409 SAME_PASSWORD
    end
    S->>A: changePassword(customer, new)
    alt The new password has more than 72 bytes
        A-->>B: 409 PASSWORD_TOO_LONG
    end
    A->>D: Save the new hash, delete all refresh tokens and email change links, save the event PasswordChanged
    S->>D: Delete all password reset links
    S->>A: startSession(customer)
    A->>D: Save the hash of a new refresh token
    C-->>B: 200 with a new access token, and a new cookie
```

Everything is one transaction. Old logins and old links must not work any more, because they may belong to a thief.

## Answer

`200 OK`, with the same body and the same cookie as the [login](post-auth-login.md):

```json
{ "accessToken": "eyJ...", "expiresInSeconds": 900 }
```

Other browsers cannot refresh any more. But their access token is valid until its 15 minutes are over.

| Status | Code | When |
|---|---|---|
| 403 | `ACCOUNT_BLOCKED` | An admin blocked the customer |
| 404 | `NOT_FOUND` | The account does not exist any more |
| 409 | `WRONG_PASSWORD` | The old password is wrong. It is not `401`, or the website would think that the login is too old |
| 409 | `SAME_PASSWORD` | The new password is the old one |
| 409 | `PASSWORD_TOO_LONG` | The new password has more than 72 bytes |
| 409 | `STALE_VERSION` | Somebody changed this customer at the same moment |
| 503 | none | Redis does not answer. Then the gateway does not allow this call, because there is no limit for wrong passwords |

## After the answer

The event `PasswordChanged` goes to `notification-service`, and it writes a message and an email. So the customer
notices it if somebody else changed the password. See [Events](../events.md).

## Read the code

1. [AuthController](../../../services/identity-service/src/main/java/com/shop/identity/api/AuthController.java) `changePassword`, `answer`
2. [AccountService](../../../services/identity-service/src/main/java/com/shop/identity/application/AccountService.java) `changePassword`, `findCustomer`, `checkPassword`
3. [AuthService](../../../services/identity-service/src/main/java/com/shop/identity/application/AuthService.java) `changePassword`, `startSession`
4. [CustomerEventService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerEventService.java) `passwordChanged`
5. [NotificationService](../../../services/notification-service/src/main/java/com/shop/notification/application/NotificationService.java) `passwordChanged` in `notification-service`
