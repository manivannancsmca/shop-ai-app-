# Unblock a customer

`POST /api/admin/customers/{id}/unblock`

The customer can log in again. The old logins do not come back, because the block deleted them. We also delete the
reason of the block.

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

```json
{ "version": 1 }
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
    B->>C: POST /api/admin/customers/{id}/unblock
    C->>S: unblock(id, version, admin)
    S->>D: Read the customer
    alt Nobody
        S-->>B: 404 NOT_FOUND
    else Another version
        S-->>B: 409 STALE_VERSION
    else Not blocked
        S-->>B: 409 NOT_BLOCKED
    end
    S->>D: Remove the time and the reason of the block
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
  "blockedAt": null,
  "blockReason": null,
  "version": 2
}
```

There is no event and no email. The log has a line with the id of the admin.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no customer with this id |
| 409 | `STALE_VERSION` | Somebody changed the customer since the admin read the page |
| 409 | `NOT_BLOCKED` | The customer is not blocked |

## Read the code

1. [AdminCustomerController](../../../services/identity-service/src/main/java/com/shop/identity/api/AdminCustomerController.java) `unblock`
2. [CustomerService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerService.java) `unblock`, `getCustomer`
3. [User](../../../services/identity-service/src/main/java/com/shop/identity/domain/User.java) `unblock`
