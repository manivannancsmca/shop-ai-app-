# Choose a new password with the link

`POST /api/auth/reset-password`

The second half of "forgot password". The secret text from the link in the email is enough, no login is needed. The
answer has no token, so the customer must log in with the new password.

| | |
|---|---|
| Who can call it | Everybody with a link from [POST /api/auth/forgot-password](post-auth-forgot-password.md) |
| Called from | [ResetPasswordPage.jsx](../../../frontend/src/features/auth/ResetPasswordPage.jsx) |
| Service | `identity-service` (9000), MySQL |
| Limit | 5 calls per minute (route `login`). The other calls with a password share this limit |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `token` | Required, up to 200 characters. The last part of the link, after `token=` |
| Body | `newPassword` | Required, 10 to 72 characters |

```json
{ "token": "the-text-from-the-link", "newPassword": "another-long-password" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as PasswordResetController
    participant S as PasswordResetService
    participant A as AuthService
    participant D as MySQL (identity)
    B->>C: POST /api/auth/reset-password
    C->>S: changePassword(token, newPassword)
    S->>D: Find the hash of the token and lock the row
    alt Not found, used before, or older than 30 minutes
        S-->>B: 409 RESET_LINK_NOT_VALID
    end
    S->>A: changePassword(user, newPassword)
    alt The password has more than 72 bytes
        A-->>B: 409 PASSWORD_TOO_LONG, the link still works
    end
    A->>D: Save the new hash, delete all refresh tokens and email change links
    opt The user is a customer, not an admin
        A->>D: Save the event PasswordChanged
    end
    S->>D: Delete all password reset links of this user
    C-->>B: 204 No Content
```

Everything is one transaction. All logins end, because an old login may belong to a thief.

## Answer

`204 No Content`, without a body and without a cookie.

An access token from before is valid until its 15 minutes are over. It cannot be refreshed any more.

| Status | Code | When |
|---|---|---|
| 409 | `RESET_LINK_NOT_VALID` | The link is unknown, too old or was used. The answer does not say which one |
| 409 | `PASSWORD_TOO_LONG` | The new password has more than 72 bytes |
| 409 | `STALE_VERSION` | Somebody changed this user at the same moment |
| 503 | none | Redis does not answer. Then the gateway does not allow this call, because there is no limit |

## After the answer

For customers, the event `PasswordChanged` goes to `notification-service`, and it writes a message and an email.
See [Events](../events.md).

## Read the code

1. [PasswordResetController](../../../services/identity-service/src/main/java/com/shop/identity/api/PasswordResetController.java) `resetPassword`
2. [PasswordResetService](../../../services/identity-service/src/main/java/com/shop/identity/application/PasswordResetService.java) `changePassword`
3. [AuthService](../../../services/identity-service/src/main/java/com/shop/identity/application/AuthService.java) `changePassword`, `hashPassword`
4. [CustomerEventService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerEventService.java) `passwordChanged`
