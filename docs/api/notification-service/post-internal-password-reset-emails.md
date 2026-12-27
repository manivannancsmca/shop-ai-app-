# Send the email with the link for a new password

`POST /internal/password-reset-emails`

`identity-service` calls this after "Forgot password". The link is a secret: with it, anyone could change the password.
So we send the email directly, and never write the link to Kafka, the database or the log.

| | |
|---|---|
| Who can call it | Only our own services (role `SERVICE`) |
| Called from | [HttpNotificationClient](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/HttpNotificationClient.java) in `identity-service`, for [POST /api/auth/forgot-password](../identity-service/post-auth-forgot-password.md) |
| Service | `notification-service` (8107), only the mail server |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `email` | Required, the address of the customer |
| Body | `fullName` | Required, for "Hello ..." in the email |
| Body | `link` | Required, the page of the website with the secret token |

```json
{
  "email": "customer@example.com",
  "fullName": "Test Customer",
  "link": "http://localhost:5173/reset-password?token=..."
}
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant I as identity-service
    participant C as InternalEmailController
    participant E as EmailSender
    participant M as Mail server
    I->>C: POST /internal/password-reset-emails
    C->>E: send(customer, "Choose a new password", text with the link)
    E->>M: Send the email now
    alt The mail server does not answer or refuses
        E-->>I: 503 EMAIL_NOT_SENT
    end
    C-->>I: 204
```

Nothing is saved, so nobody tries again. `identity-service` calls this in the background and only writes an error into
its log. The person at the browser does not see it and can ask for a new link after one minute.

## Answer

`204 No Content`, without a body. The mail server has the email now.

| Status | Code | When |
|---|---|---|
| 503 | `EMAIL_NOT_SENT` | The mail server does not answer or does not take the email |

## Read the code

1. [PasswordResetService](../../../services/identity-service/src/main/java/com/shop/identity/application/PasswordResetService.java) `sendLink` in `identity-service`
2. [InternalEmailController](../../../services/notification-service/src/main/java/com/shop/notification/api/InternalEmailController.java) `sendPasswordReset`
3. [EmailSender](../../../services/notification-service/src/main/java/com/shop/notification/application/EmailSender.java) `send`
4. [ApiExceptionHandler](../../../services/notification-service/src/main/java/com/shop/notification/api/ApiExceptionHandler.java) `handleMailProblem`
