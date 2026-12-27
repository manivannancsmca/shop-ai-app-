# Disconnect two products

`DELETE /api/admin/products/{id}/matches/{otherId}`

After this, the two products do not show each other in "Goes well with" any more. A second click does no harm.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [MatchBox.jsx](../../../frontend/src/features/admin/MatchBox.jsx) |
| Service | `product-command-service` (8101), MySQL |
| Limit | 120 calls per minute (route `products-admin`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `id` | The id of the first product |
| Address | `otherId` | The id of the other product. Not the same as `id` |

The order of the two ids is not important.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as ProductMatchController
    participant S as ProductMatchService
    participant D as MySQL (product_command)
    B->>C: DELETE /api/admin/products/16/matches/21
    C->>S: disconnect(product, other)
    alt The two ids are the same
        S-->>B: 409 SAME_PRODUCT
    end
    S->>D: Look for the pair
    opt There is one
        S->>D: Delete it
    end
    C-->>B: 204 No Content
```

## Answer

`204 No Content`, without a body. The answer is the same if the two were not connected, or if a product does not exist.

| Status | Code | When |
|---|---|---|
| 409 | `SAME_PRODUCT` | Both ids are the same |

## Read the code

1. [ProductMatchController](../../../services/product-command-service/src/main/java/com/shop/productcommand/api/ProductMatchController.java) `disconnect`
2. [ProductMatchService](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductMatchService.java) `disconnect`
3. [ProductMatchRepository](../../../services/product-command-service/src/main/java/com/shop/productcommand/application/ProductMatchRepository.java) `findByFirstIdAndSecondId`
