# Delete my account

`POST /api/auth/delete-account`

Deletes the account for ever. We ask for the password again, because somebody else could sit at the open page.
It is a POST and not a DELETE, because it needs a body.

| | |
|---|---|
| Who can call it | A customer. The gateway lets all calls to `/api/auth/` through, so `identity-service` checks the role |
| Called from | [AuthProvider.jsx](../../../frontend/src/features/auth/AuthProvider.jsx) |
| Service | `identity-service` (9000), MySQL. It asks `order-service` (8105) |
| Limit | 5 calls per minute (route `login`). The other calls with a password share this limit |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `password` | Required, up to 200 characters |

```json
{ "password": "a-long-password" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as AuthController
    participant S as AccountService
    participant D as MySQL (identity)
    participant O as order-service
    B->>C: POST /api/auth/delete-account
    C->>S: delete(customer, password)
    S->>D: Read the customer
    alt Deleted or blocked
        S-->>B: 404 NOT_FOUND or 403 ACCOUNT_BLOCKED
    else Wrong password
        S-->>B: 409 WRONG_PASSWORD
    end
    S->>O: GET /internal/customers/{id}/unfinished-orders
    alt No answer
        S-->>B: 503 SERVICE_UNAVAILABLE
    else One or more
        S-->>B: 409 ORDERS_NOT_FINISHED
    end
    S->>D: Delete all tokens, all links and the user, and save the event CustomerDeleted, in one transaction
    S-->>C: The deleted customer
    C->>C: Start the last email in the background
    C-->>B: 204, and the cookie is deleted
```

## Answer

`204 No Content`, without a body. The header deletes the refresh cookie:

```
Set-Cookie: refresh_token=; Path=/api/auth; Max-Age=0; Expires=...; Secure; HttpOnly; SameSite=Strict
```

| Status | Code | When |
|---|---|---|
| 403 | `ACCOUNT_BLOCKED` | An admin blocked the customer |
| 404 | `NOT_FOUND` | The account does not exist any more |
| 409 | `WRONG_PASSWORD` | The password is wrong |
| 409 | `ORDERS_NOT_FINISHED` | There is an order or a return that is not finished |
| 409 | `STALE_VERSION` | Somebody changed this customer at the same moment |
| 503 | `SERVICE_UNAVAILABLE` | `order-service` does not answer, so we cannot check the orders. Nothing is deleted |
| 503 | none | Redis does not answer. Then the gateway does not allow this call, because there is no limit for wrong passwords |

An access token from before is valid until its 15 minutes are over, but there is no account behind it any more.

## After the answer

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant I as identity-service
    participant K as Kafka
    participant N as notification-service
    participant X as cart, order, product-command and payment
    par
        I->>N: Last email: your account is deleted (only one try)
    and
        I->>K: CustomerDeleted, with only the customer id
        K->>X: Each service deletes the personal data, payment-service updates its search
        K->>N: Deletes the messages and the questions of the customer
    end
```

The last email has only one try. For a second try we would have to keep the address, and we just promised to delete it.
`order-service` keeps the old orders for the bookkeeping, but without the name and the address.
See [Events](../events.md).

## Read the code

1. [AuthController](../../../services/identity-service/src/main/java/com/shop/identity/api/AuthController.java) `deleteAccount`, `deleteCookie`
2. [AccountService](../../../services/identity-service/src/main/java/com/shop/identity/application/AccountService.java) `delete`, `findCustomer`, `checkPassword`
3. [HttpOrderClient](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/HttpOrderClient.java) `countUnfinished`
4. [CustomerEventService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerEventService.java) `customerDeleted`
5. [AccountDeletedEmailService](../../../services/identity-service/src/main/java/com/shop/identity/application/AccountDeletedEmailService.java) `send`
