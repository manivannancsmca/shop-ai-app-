# Show which orders reserve a product

`GET /api/admin/stock/{productId}/reservations`

Gives the orders that hold pieces of this product: they wait for the payment, or they are paid but not shipped yet.
The oldest order is the first one.

| | |
|---|---|
| Who can call it | An admin |
| Called from | [ReservedOrders.jsx](../../../frontend/src/features/admin/ReservedOrders.jsx), in the side panel of the stock page. Only when the product has reserved pieces |
| Service | `inventory-service` (8104), MySQL |
| Limit | 120 calls per minute (route `stock`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Address | `productId` | The id of the product |

There are no pages. It is always at most the 50 oldest orders.

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as StockAdminController
    participant S as StockService
    participant D as MySQL
    B->>C: GET /api/admin/stock/16/reservations
    C->>S: findOpenReservations(16)
    S->>D: Read at most 50 rows of reservations with the status RESERVED or COMMITTED
    S-->>C: Reservations
    C-->>B: 200 with the list
```

## Answer

`200 OK`. `status` is `RESERVED` (the order waits for the payment) or `COMMITTED` (the order is paid, but not shipped yet).

```json
[
  { "orderId": 12, "quantity": 2, "status": "COMMITTED" },
  { "orderId": 13, "quantity": 3, "status": "RESERVED" }
]
```

No special errors. For a product without open orders, and for an unknown product, the list is empty.

## Read the code

1. [StockAdminController](../../../services/inventory-service/src/main/java/com/shop/inventory/api/StockAdminController.java) `openReservations`
2. [StockService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/StockService.java) `findOpenReservations`
3. [ReservationService](../../../services/inventory-service/src/main/java/com/shop/inventory/application/ReservationService.java) (reserves the pieces, and changes the status)
