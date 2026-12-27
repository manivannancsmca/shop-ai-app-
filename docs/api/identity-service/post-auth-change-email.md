# Ask for a new email address

`POST /api/auth/change-email`

Sends a link to the new address. The email of the account does not change yet. This happens only when the customer
opens the link, see [POST /api/auth/confirm-email](post-auth-confirm-email.md). So we know that the address is right.

| | |
|---|---|
| Who can call it | A customer. The gateway lets all calls to `/api/auth/` through, so `identity-service` checks the role |
| Called from | [ChangeEmail.jsx](../../../frontend/src/features/account/ChangeEmail.jsx) |
| Service | `identity-service` (9000), MySQL. It asks `notification-service` (8107) to send the email |
| Limit | 5 calls per minute (route `login`). The other calls with a password share this limit |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `password` | Required, up to 200 characters. The password that the account has now |
| Body | `newEmail` | Required, a valid email address, up to 200 characters. We save it in small letters |

```json
{ "password": "a-long-password", "newEmail": "new.address@example.com" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as EmailChangeController
    participant S as EmailChangeService
    participant D as MySQL (identity)
    participant N as notification-service
    B->>C: POST /api/auth/change-email
    C->>S: sendLink(customer, password, newEmail)
    S->>D: Read the customer
    alt Deleted or blocked
        S-->>B: 404 NOT_FOUND or 403 ACCOUNT_BLOCKED
    else Wrong password
        S-->>B: 409 WRONG_PASSWORD
    else The customer has this address already
        S-->>B: 409 SAME_EMAIL
    end
    S->>D: Does an account use the new address? Did we send a link in the last minute?
    alt The address is used
        S-->>B: 409 EMAIL_ALREADY_USED
    else A link less than one minute ago
        S-->>B: 409 EMAIL_JUST_SENT
    end
    S->>D: Delete the old link, save the hash of the new one and the event EmailChangeRequested
    S->>N: POST /internal/email-change-emails with the link
    alt The email cannot be sent
        S-->>B: 503 SERVICE_UNAVAILABLE, and nothing is saved
    end
    C-->>B: 202 Accepted
```

The email is the last step of the transaction. So if it does not work, the customer can try again at once.

## Answer

`202 Accepted`, without a body. The link is valid for 30 minutes, and only the newest link works.

| Status | Code | When |
|---|---|---|
| 403 | `ACCOUNT_BLOCKED` | An admin blocked the customer |
| 404 | `NOT_FOUND` | The account does not exist any more |
| 409 | `WRONG_PASSWORD` | The password is wrong |
| 409 | `SAME_EMAIL` | This is already the email of the account |
| 409 | `EMAIL_ALREADY_USED` | An account uses this address. So a customer who is logged in can learn this |
| 409 | `EMAIL_JUST_SENT` | We sent a link less than one minute ago |
| 503 | `SERVICE_UNAVAILABLE` | `notification-service` does not answer, or the mail server does not work |
| 503 | none | Redis does not answer. Then the gateway does not allow this call, because there is no limit for wrong passwords |

## After the answer

The event `EmailChangeRequested` goes to `notification-service`. It writes a message and an email to the **old** address.
So the customer notices it if somebody else did this. See [Events](../events.md).

## Read the code

1. [EmailChangeController](../../../services/identity-service/src/main/java/com/shop/identity/api/EmailChangeController.java) `changeEmail`
2. [EmailChangeService](../../../services/identity-service/src/main/java/com/shop/identity/application/EmailChangeService.java) `sendLink`, `checkIsFree`
3. [AccountService](../../../services/identity-service/src/main/java/com/shop/identity/application/AccountService.java) `findCustomer`, `checkPassword`
4. [HttpNotificationClient](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/HttpNotificationClient.java) `sendEmailChangeEmail`
5. [InternalEmailController](../../../services/notification-service/src/main/java/com/shop/notification/api/InternalEmailController.java) `sendEmailChange` in `notification-service`
