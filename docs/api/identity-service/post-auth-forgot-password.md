# Ask for a link to choose a new password

`POST /api/auth/forgot-password`

Sends an email with a link, if there is an account with this address. The answer comes before we even look for the
account. So the answer never tells if somebody has an account.

| | |
|---|---|
| Who can call it | Everybody |
| Called from | [ForgotPasswordPage.jsx](../../../frontend/src/features/auth/ForgotPasswordPage.jsx) |
| Service | `identity-service` (9000), MySQL. It asks `notification-service` (8107) to send the email |
| Limit | 5 calls per minute (route `login`). The other calls with a password share this limit |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `email` | Required, a valid email address, up to 200 characters |

```json
{ "email": "test.customer@example.com" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as PasswordResetController
    participant S as PasswordResetService
    B->>C: POST /api/auth/forgot-password
    C->>S: sendLink(email), this starts in the background (@Async)
    C-->>B: 202 Accepted, at once
    Note over S: The rest happens later, see "After the answer"
```

## Answer

`202 Accepted`, without a body. The answer is the same, and equally fast, in all these cases:

- the account exists, and we send a link
- there is no account with this email
- we sent a link less than one minute ago, so now we send none
- the email cannot be sent. Only the log knows it

| Status | Code | When |
|---|---|---|
| 503 | none | Redis does not answer. Then the gateway does not allow this call, because there is no limit |

## After the answer

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant S as PasswordResetService
    participant D as MySQL (identity)
    participant N as notification-service
    S->>D: Read the user with this email
    alt No such user
        S->>S: Stop
    end
    S->>D: Was there a link in the last minute?
    alt Yes
        S->>S: Stop, so nobody can fill the mailbox of somebody else
    end
    S->>D: Save the hash of a new link. It is valid for 30 minutes
    S->>N: POST /internal/password-reset-emails with the link
    N->>N: Send the email directly, and save nothing
    opt It fails
        S->>S: Write an error into the log. There is no second try
    end
```

The link opens the page `/reset-password` of the website, and this page calls
[POST /api/auth/reset-password](post-auth-reset-password.md). The link is a secret, so it is never in Kafka or
in the log, and MySQL has only its hash. This is why there is no event here.

Good to know:

- Admins and blocked customers get a link too. But a blocked customer still cannot log in.
- A new link does not stop an older one. Each link works for its 30 minutes, until the password changes.

## Read the code

1. [PasswordResetController](../../../services/identity-service/src/main/java/com/shop/identity/api/PasswordResetController.java) `forgotPassword`
2. [PasswordResetService](../../../services/identity-service/src/main/java/com/shop/identity/application/PasswordResetService.java) `sendLink`
3. [HttpNotificationClient](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/HttpNotificationClient.java) `sendPasswordResetEmail`
4. [InternalEmailController](../../../services/notification-service/src/main/java/com/shop/notification/api/InternalEmailController.java) `sendPasswordReset` in `notification-service`
