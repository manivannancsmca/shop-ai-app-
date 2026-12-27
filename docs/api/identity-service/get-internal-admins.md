# Get the ids of all admins

`GET /internal/admins`

`notification-service` asks here who gets an email when something is wrong in the shop, or when questions of customers
wait for an answer.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role SERVICE |
| Called from | [HttpUserClient](../../../services/notification-service/src/main/java/com/shop/notification/infrastructure/HttpUserClient.java) of `notification-service`, for [AlertService](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertService.java) and [MorningEmailJob](../../../services/notification-service/src/main/java/com/shop/notification/application/MorningEmailJob.java) |
| Service | `identity-service` (9000), MySQL |
| Limit | None, it does not go through the gateway |

## Request

Nothing.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant N as notification-service
    participant C as InternalUserController
    participant D as MySQL (identity)
    N->>C: GET /internal/admins
    C->>D: Ids of all users with the role ADMIN (UserRepository)
    D-->>C: Ids
    C-->>N: 200 with a list
    N->>N: Save one email for each admin
```

A few seconds later, `EmailJob` asks [GET /internal/users/{id}](get-internal-users-id.md) for each address and sends the
emails.

## Answer

`200 OK` with a list of ids:

```json
["3f8a1b2c-5d6e-4f70-9a8b-1c2d3e4f5a66"]
```

No special errors.

## Read the code

1. [InternalUserController](../../../services/identity-service/src/main/java/com/shop/identity/api/InternalUserController.java) `getAdminIds`
2. [UserRepository](../../../services/identity-service/src/main/java/com/shop/identity/application/UserRepository.java) `findIdsByRole`
3. [AlertService](../../../services/notification-service/src/main/java/com/shop/notification/application/AlertService.java) `sendToAdmins` in `notification-service`
4. [MorningEmailJob](../../../services/notification-service/src/main/java/com/shop/notification/application/MorningEmailJob.java) `tellAdmins` in `notification-service`
