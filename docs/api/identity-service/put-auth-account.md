# Change my name

`PUT /api/auth/account`

Changes the name of the customer. The email has its own way, see
[POST /api/auth/change-email](post-auth-change-email.md). Old orders keep the old name, because it was on the parcel.

| | |
|---|---|
| Who can call it | A customer. The gateway lets all calls to `/api/auth/` through, so `identity-service` checks the role |
| Called from | [ChangeName.jsx](../../../frontend/src/features/account/ChangeName.jsx) |
| Service | `identity-service` (9000), MySQL |
| Limit | 120 calls per minute (route `identity`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Body | `fullName` | Required, up to 100 characters. We remove spaces at the start and at the end |

```json
{ "fullName": "Test Customer" }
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
    B->>C: PUT /api/auth/account
    C->>S: changeName(customer, fullName)
    S->>D: Read the customer
    alt The account was deleted
        S-->>B: 404 NOT_FOUND
    else An admin blocked the customer
        S-->>B: 403 ACCOUNT_BLOCKED
    end
    S->>D: Save the name and the event CustomerChanged, in one transaction
    S-->>C: Customer
    C-->>B: 200 with email and name
```

## Answer

`200 OK`:

```json
{ "email": "test.customer@example.com", "fullName": "Test Customer" }
```

| Status | Code | When |
|---|---|---|
| 403 | `ACCOUNT_BLOCKED` | An admin blocked the customer |
| 404 | `NOT_FOUND` | The account does not exist any more |
| 409 | `STALE_VERSION` | Somebody changed this customer at the same moment |

## After the answer

The event `CustomerChanged` has only the customer id, not the new name. `payment-service` asks for the name with
[POST /internal/users/list](post-internal-users-list.md) and updates its search. See [Events](../events.md).

## Read the code

1. [AuthController](../../../services/identity-service/src/main/java/com/shop/identity/api/AuthController.java) `changeName`
2. [AccountService](../../../services/identity-service/src/main/java/com/shop/identity/application/AccountService.java) `changeName`, `findCustomer`
3. [CustomerEventService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerEventService.java) `customerChanged`
