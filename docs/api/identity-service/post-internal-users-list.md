# Get the emails and names of many users

`POST /internal/users/list`

One call for up to 500 users. `payment-service` needs the names for the payment search of the admins. It is a POST,
because so many ids are too long for an address.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role SERVICE |
| Called from | [HttpCustomerClient](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpCustomerClient.java) of `payment-service`, for [PaymentIndexService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentIndexService.java) |
| Service | `identity-service` (9000), MySQL |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | A list of ids | Required, up to 500 ids |

```json
["0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11", "7c2d9f10-3b5e-4d6a-8f7b-2e1d0c9b8a22"]
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant P as payment-service
    participant C as InternalUserController
    participant D as MySQL (identity)
    P->>C: POST /internal/users/list
    C->>D: Read all users with these ids (UserRepository)
    D-->>C: Only the users that exist
    C-->>P: 200 with a list
```

## Answer

`200 OK`. A user who does not exist is not in the list. So the list can be shorter than the question:

```json
[
  { "id": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11", "email": "test.customer@example.com", "fullName": "Test Customer" }
]
```

`payment-service` uses this: for a deleted account it finds nothing, and removes the name and the email from its search.

| Status | Code | When |
|---|---|---|
| 400 | none | More than 500 ids |

## Read the code

1. [InternalUserController](../../../services/identity-service/src/main/java/com/shop/identity/api/InternalUserController.java) `getUsers`
2. [HttpCustomerClient](../../../services/payment-service/src/main/java/com/shop/payment/infrastructure/HttpCustomerClient.java) `getCustomers` in `payment-service`
3. [PaymentIndexService](../../../services/payment-service/src/main/java/com/shop/payment/application/PaymentIndexService.java) `copyNext`, `toDocument` in `payment-service`
