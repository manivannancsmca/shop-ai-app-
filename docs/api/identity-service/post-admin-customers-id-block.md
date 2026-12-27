# Block a customer

`POST /api/admin/customers/{id}/block`

The customer cannot log in any more, and all logins end. The customer never sees the reason, only other admins do.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [CustomerPanel.jsx](../../../frontend/src/features/admin/CustomerPanel.jsx) |
| Service | `identity-service` (9000), MySQL |
| Limit | 120 calls per minute (route `customers-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the customer |
| Body | `version` | Required. The version that the admin has seen, from [GET /api/admin/customers/{id}](get-admin-customers-id.md) |
| Body | `reason` | Required, up to 300 characters |

```json
{ "version": 0, "reason": "Many returns without a product" }
```

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser (admin)
    participant C as AdminCustomerController
    participant S as CustomerService
    participant D as MySQL (identity)
    B->>C: POST /api/admin/customers/{id}/block
    C->>S: block(id, version, reason, admin)
    S->>D: Read the customer
    alt Nobody
        S-->>B: 404 NOT_FOUND
    else Another version
        S-->>B: 409 STALE_VERSION
    else Blocked already
        S-->>B: 409 ALREADY_BLOCKED
    end
    S->>D: Save the time and the reason of the block
    S->>D: Delete all refresh tokens of the customer
    S-->>C: Customer
    C-->>B: 200 with the customer
```

## Answer

`200 OK` with the customer and the new version:

```json
{
  "id": "0b9c6d0e-0f4b-4a43-9a4e-1f0f6f2f3a11",
  "email": "test.customer@example.com",
  "fullName": "Test Customer",
  "createdAt": "2026-12-20T09:15:00Z",
  "blockedAt": "2026-12-27T12:30:00Z",
  "blockReason": "Many returns without a product",
  "version": 1
}
```

The block does not stop everything at once. An open page still has an access token, for at most 15 minutes. The other
services accept it, because they do not ask `identity-service` about each call. Only the account pages refuse it at once.
There is no event and no email.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no customer with this id. Admins cannot be blocked |
| 409 | `STALE_VERSION` | Somebody changed the customer since the admin read the page |
| 409 | `ALREADY_BLOCKED` | The customer is blocked already |

## Read the code

1. [AdminCustomerController](../../../services/identity-service/src/main/java/com/shop/identity/api/AdminCustomerController.java) `block`
2. [CustomerService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerService.java) `block`, `getCustomer`
3. [User](../../../services/identity-service/src/main/java/com/shop/identity/domain/User.java) `block`
4. [AuthService](../../../services/identity-service/src/main/java/com/shop/identity/application/AuthService.java) `login`, `refresh` refuse a blocked customer
