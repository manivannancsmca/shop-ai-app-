# See one customer

`GET /api/admin/customers/{id}`

Gives one customer to an admin. The answer has a `version`. The admin needs it to
[block](post-admin-customers-id-block.md) or [unblock](post-admin-customers-id-unblock.md) the customer.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [adminHooks.js](../../../frontend/src/features/admin/adminHooks.js) |
| Service | `identity-service` (9000), MySQL |
| Limit | 120 calls per minute (route `customers-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the customer |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser (admin)
    participant C as AdminCustomerController
    participant S as CustomerService
    participant D as MySQL (identity)
    B->>C: GET /api/admin/customers/{id}
    C->>S: getCustomer(id)
    S->>D: Read the user with this id and the role CUSTOMER
    alt Nobody
        S-->>B: 404 NOT_FOUND
    end
    S-->>C: Customer
    C-->>B: 200 with the customer
```

## Answer

`200 OK`:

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

`blockedAt` and `blockReason` are `null` if the customer is not blocked. `createdAt` is `null` for very old accounts.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | There is no customer with this id. The id of an admin gives this answer too |

## Read the code

1. [AdminCustomerController](../../../services/identity-service/src/main/java/com/shop/identity/api/AdminCustomerController.java) `get`
2. [CustomerService](../../../services/identity-service/src/main/java/com/shop/identity/application/CustomerService.java) `getCustomer`
3. [CustomerResponse](../../../services/identity-service/src/main/java/com/shop/identity/api/CustomerResponse.java) `from`
