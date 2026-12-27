# Connect two products that go well together

`PUT /api/admin/products/{id}/matches/{otherId}`

After this, each of the two products shows the other one in "Goes well with", if both are for sale. Two equal calls give
the same result. A product can have 6 matches.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [MatchBox.jsx](../../../frontend/src/features/admin/MatchBox.jsx), [add-groceries.mjs](../../../scripts/groceries/add-groceries.mjs) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the first product |
| Address | `otherId` | The id of the other product. Not the same as `id` |

There is no body. The order of the two ids is not important.

## Flow

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductMatchController
    participant S as ProductMatchService
    participant D as MySQL (product_command)
    B->>C: PUT /api/admin/products/16/matches/21
    C->>S: connect(product, other)
    alt The two ids are the same
        S-->>B: 409 SAME_PRODUCT
    end
    S->>D: Is there already such a pair?
    alt Yes
        S-->>B: 204, nothing changes
    end
    loop For each of the two products
        S->>D: Read the product and its matches
        alt No such product
            S-->>B: 404 NOT_FOUND
        else It already has 6 matches
            S-->>B: 409 TOO_MANY_MATCHES
        end
    end
    S->>D: Save the pair, the smaller id first
    C-->>B: 204 No Content
```

Retired products do not count for the 6 places. Otherwise they would take the places forever.
The server does not check the status of the two products. The website offers only published ones.

## Answer

`204 No Content`, without a body.

| Status | Code | When |
|---|---|---|
| 404 | `NOT_FOUND` | One of the two products does not exist |
| 409 | `SAME_PRODUCT` | Both ids are the same |
| 409 | `TOO_MANY_MATCHES` | One of the two products already has 6 matches. The text of the error says which one |
| 409 | `DATA_CONFLICT` | Two calls saved the same pair at the same moment |

## Read the code

1. [ProductMatchController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductMatchController.java) `connect`
2. [ProductMatchService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductMatchService.java) `connect`, `checkHasPlace`
3. [ProductMatch](../../../services/product-command-service/src/main/java/com/shop/productcommand/domain/ProductMatch.java): why the smaller id is always first
