# Send the link that confirms a new email address

`POST /internal/email-change-emails`

`identity-service` calls this when a customer wants another email address. The email goes to the *new* address.
The link is a secret, so we send the email directly and never write the link to Kafka, the database or the log.

| | |
|---|---|
| Who can call it | Only our own services (role `SERVICE`) |
| Called from | [HttpNotificationClient](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/HttpNotificationClient.java) in `identity-service`, for [POST /api/auth/change-email](../identity-service/post-auth-change-email.md) |
| Service | `notification-service` (8107), only the mail server |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `email` | Required, the new address |
| Body | `fullName` | Required, for "Hello ..." in the email |
| Body | `link` | Required, the page of the website with the secret token |

```json
{
  "email": "new-address@example.com",
  "fullName": "Test Customer",
  "link": "http://localhost:5173/confirm-email?token=..."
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
    I->>C: POST /internal/email-change-emails
    C->>E: send(customer, "Confirm your new email address", text with the link)
    E->>M: Send the email now
    alt The mail server does not answer or refuses
        E-->>I: 503 EMAIL_NOT_SENT
        I->>I: Undo everything, so the customer can try again
    end
    C-->>I: 204
```

Here the customer waits for the result, not as with [the password email](post-internal-password-reset-emails.md).
If the email cannot be sent, `identity-service` saves nothing and tells the customer to try again later.

The *old* address gets a warning too. It comes with the event `EmailChangeRequested`, see [Events](../events.md).

## Answer

`204 No Content`, without a body. The mail server has the email now.

| Status | Code | When |
|---|---|---|
| 503 | `EMAIL_NOT_SENT` | The mail server does not answer or does not take the email |

## Read the code

1. [EmailChangeService](../../../services/identity-service/src/main/java/com/shop/identity/application/EmailChangeService.java) `sendLink` in `identity-service`
2. [InternalEmailController](../../../services/notification-service/src/main/java/com/shop/notification/api/InternalEmailController.java) `sendEmailChange`
3. [EmailSender](../../../services/notification-service/src/main/java/com/shop/notification/application/EmailSender.java) `send`
4. [ApiExceptionHandler](../../../services/notification-service/src/main/java/com/shop/notification/api/ApiExceptionHandler.java) `handleMailProblem`
