# Show the delivery times for a PIN code

`GET /api/delivery-slots`

In eight big cities, our own team brings the orders, and the customer can choose a time. This API gives the times for
the checkout. Everywhere else, a courier brings the order, and the list is empty.

| | |
|---|---|
| Who can call it | A customer, with the token of the browser. An AI application cannot call it |
| Called from | [orderHooks.js](../../../frontend/src/features/orders/orderHooks.js) (`useDeliveryTimes`), for [CheckoutForm.jsx](../../../frontend/src/features/orders/CheckoutForm.jsx) |
| Service | `order-service` (8105), MySQL |
| Limit | 120 calls per minute (route `orders`) |

## Request

| Where | Name | Rule |
|---|---|---|
| Query | `pinCode` | Required, 6 digits |

## Flow

```mermaid
%%{init: {"sequence": {"wrap": true, "width": 190, "actorMargin": 45}}}%%
sequenceDiagram
    autonumber
    participant B as Browser
    participant C as DeliveryController
    participant S as DeliveryService
    participant D as MySQL (orders)
    B->>C: GET /api/delivery-slots?pinCode=600001
    C->>S: findSlots(pinCode, now)
    S->>S: Look at the first 3 digits. Which big city is it?
    alt Not a big city
        S-->>B: 200 without a city and without times
    end
    S->>D: Read the delivery times of this city
    S->>D: Count the orders of each time from today on
    S->>D: Read the days without delivery
    S->>S: Put the days and the times together
    S-->>C: City and times
    C-->>B: 200 with the list
```

The rules for the days (all times are in India):

- The first day is tomorrow. From 6 pm on, it is the day after tomorrow.
- The last day is 7 days from today.
- No Sundays, and no days that an admin [closed](put-admin-delivery-times-closed-days-day.md).
- Only delivery times that are active on this weekday.

## Answer

`200 OK`. A full time is in the list too, with `full: true`, so the customer sees why it cannot be chosen.

```json
{
  "city": "Chennai",
  "slots": [
    { "windowId": 3, "day": "2026-12-29", "time": "10 am to 1 pm", "full": false },
    { "windowId": 4, "day": "2026-12-29", "time": "4 pm to 7 pm", "full": true }
  ]
}
```

For any other place, `city` is `null` and `slots` is empty. The customer sends `windowId` and `day` back in
[POST /api/quotes](post-quotes.md). This list reserves no place, so the time can be full a moment later.

No special errors.

## Read the code

1. [DeliveryController](../../../services/order-service/src/main/java/com/shop/order/api/DeliveryController.java) `list`
2. [DeliveryService](../../../services/order-service/src/main/java/com/shop/order/application/DeliveryService.java) `findSlots`, `findOpenDays`
3. [BigCity](../../../services/order-service/src/main/java/com/shop/order/domain/BigCity.java) `find`
4. [DeliverySlotsResponse](../../../services/order-service/src/main/java/com/shop/order/api/DeliverySlotsResponse.java) `from`
