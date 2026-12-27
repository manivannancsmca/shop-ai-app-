# Send the last email after an account is deleted

`POST /internal/account-deleted-emails`

`identity-service` calls this after a customer deleted the account. We must not keep the email address any more. So we
send the email directly, and write the address neither to Kafka nor to the database.

| | |
|---|---|
| Who can call it | Only our own services (role `SERVICE`) |
| Called from | [HttpNotificationClient](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/HttpNotificationClient.java) in `identity-service`, for [POST /api/auth/delete-account](../identity-service/post-auth-delete-account.md) |
| Service | `notification-service` (8107), only the mail server |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `email` | Required, the address of the deleted account |
| Body | `fullName` | Required, for "Hello ..." in the email |

```json
{ "email": "customer@example.com", "fullName": "Test Customer" }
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
    I->>I: The account is deleted already
    I->>C: POST /internal/account-deleted-emails
    C->>E: send(customer, "Your account is deleted", text)
    E->>M: Send the email now
    alt The mail server does not answer or refuses
        E-->>I: 503 EMAIL_NOT_SENT
    end
    C-->>I: 204
```

There is only one try. To try again later, somebody would have to keep the address. `identity-service` calls this in the
background, so the customer does not wait for it. After an error, it only writes a warning into its log.

The other data of the customer goes away with the event `CustomerDeleted`, see [Events](../events.md).

## Answer

`204 No Content`, without a body. The mail server has the email now.

| Status | Code | When |
|---|---|---|
| 503 | `EMAIL_NOT_SENT` | The mail server does not answer or does not take the email |

## Read the code

1. [AccountDeletedEmailService](../../../services/identity-service/src/main/java/com/shop/identity/application/AccountDeletedEmailService.java) `send` in `identity-service`
2. [InternalEmailController](../../../services/notification-service/src/main/java/com/shop/notification/api/InternalEmailController.java) `sendAccountDeleted`
3. [EmailSender](../../../services/notification-service/src/main/java/com/shop/notification/application/EmailSender.java) `send`
4. [ApiExceptionHandler](../../../services/notification-service/src/main/java/com/shop/notification/api/ApiExceptionHandler.java) `handleMailProblem`
