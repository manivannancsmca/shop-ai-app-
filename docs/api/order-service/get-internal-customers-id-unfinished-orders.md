# Count the open orders of a customer

`GET /internal/customers/{id}/unfinished-orders`

`identity-service` asks this before it deletes an account. A customer cannot delete the account while an order or a
return is not finished, because we still need the address.

| | |
|---|---|
| Who can call it | Only our own services, with a token with the role `SERVICE` |
| Called from | [HttpOrderClient](../../../services/identity-service/src/main/java/com/shop/identity/infrastructure/HttpOrderClient.java) in `identity-service`, for [POST /api/auth/delete-account](../identity-service/post-auth-delete-account.md) |
| Service | `order-service` (8105), MySQL |
| Limit | None, it does not go through the gateway |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the customer. There is no check if this customer exists |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant I as identity-service
    participant C as InternalCustomerController
    participant S as CustomerDataService
    participant D as MySQL (orders)
    I->>C: GET /internal/customers/0b9c6d0e.../unfinished-orders
    C->>S: countUnfinished(customer)
    S->>D: Count the orders that are not DELIVERED, CANCELLED or REFUNDED
    S->>D: Count the returns that are not REFUNDED or REFUSED
    S-->>C: The sum of both numbers
    C-->>I: 200 with the number
```

If the number is not 0, `identity-service` answers the customer with `409 ORDERS_NOT_FINISHED`. If `order-service` does
not answer, `identity-service` does not delete the account.

## Answer

`200 OK`. `count` is the number of open orders and open returns together. For an unknown customer it is 0.

```json
{ "count": 1 }
```

No special errors.

## Read the code

1. [InternalCustomerController](../../../services/order-service/src/main/java/com/shop/order/api/InternalCustomerController.java) `countUnfinished`
2. [CustomerDataService](../../../services/order-service/src/main/java/com/shop/order/application/CustomerDataService.java) `countUnfinished`
3. [AccountService](../../../services/identity-service/src/main/java/com/shop/identity/application/AccountService.java) `delete` in `identity-service`
