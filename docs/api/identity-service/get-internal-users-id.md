# Get the email and name of one user

`GET /internal/users/{id}`

Other services know only the customer id. Before `notification-service` sends an email, it asks here for the address.
So the email address is in one database only. The id of an admin works too.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role SERVICE |
| Called from | [HttpUserClient](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/HttpUserClient.java) of `notification-service`, for [EmailJob](../../../services/notification-service/src/main/java/com/shop/notification/application/EmailJob.java) |
| Service | `identity-service` (9000), MySQL |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the user |

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant N as notification-service
    participant C as InternalUserController
    participant D as MySQL (identity)
    N->>C: GET /internal/users/{id}
    C->>D: Read the user (UserRepository)
    alt Nobody
        C-->>N: 404 without a body
    end
    C-->>N: 200 with email and name
```

## Answer

`200 OK`:

```json
{ "email": "test.customer@example.com", "fullName": "Test Customer" }
```

| Status | Code | When |
|---|---|---|
| 404 | none | There is no user with this id, for example because the customer deleted the account |

## Read the code

1. [InternalUserController](../../../services/identity-service/src/main/java/com/shop/identity/api/InternalUserController.java) `getUser`
2. [HttpUserClient](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/HttpUserClient.java) `getUser` in `notification-service`
