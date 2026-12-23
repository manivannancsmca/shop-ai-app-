# Shop AI

We build this shop one application at a time. These Spring Boot applications are ready:

| Phase | Application | Job | Port | Database |
|---|---|---|---|---|
| 1 | `product-command-service` | **Write**: admins create and change products | 8101 | MySQL |
| 1 | `product-query-service` | **Read**: customers search and view products | 8102 | Elasticsearch |
| 2 | `inventory-service` | Counts the stock, and reserves it for orders | 8104 | MySQL |
| 2 | `order-service` | Quotes, orders and the order status | 8105 | MySQL |

## Phase 1: how the two product applications work together

They never call each other. They are connected by events.

```
Admin
  | 1. change the price
  v
product-command-service
  | 2. save the product AND an event, in one transaction
  v
MySQL (products + outbox_event)
  | 3. Debezium sees the new outbox_event row
  v
Kafka topic: product.events.v1
  | 4. ProductEventListener receives the event
  v
product-query-service
  | 5. save a copy, made for searching
  v
Elasticsearch  <--- 6. customer searches
```

The search result changes a few seconds after the admin saves. This is called *eventual consistency*.

## Phase 2: how an order works

**Step 1: the quote.** The customer sends products and quantities, but never a price. `order-service`
asks `product-command-service` for the price and `inventory-service` for the stock, over HTTP, because
it needs the answers now. It saves the offer for 15 minutes. If a service does not answer, the customer
gets a clear `503` error. We never guess a price.

**Step 2: the order.** The customer accepts the quote. From here everything works with events:

```
order-service                        Kafka                         inventory-service

save order: PLACED          ---- OrderPlaced ------------->   enough stock for every item?

status: STOCK_RESERVED      <--- StockReserved ------------   yes: reserve all items

status: CANCELLED           <--- StockRejected ------------   no: reserve nothing

customer cancels, or
no payment in 15 minutes:
status: CANCELLED           ---- OrderCancelled ---------->   put the items back
                                                              (StockReleased)
```

This is the **saga pattern**. An order changes two databases, and one transaction cannot cover both.
So each service does its own small transaction and tells the others with an event. If a later step
fails, another event undoes the earlier step. No service is the boss: each one only reacts to events.
This style is called *choreography*.

There is no payment yet, so every order is cancelled after 15 minutes. You can change
`payment-timeout` in the `application.yml` of `order-service`.

**Read the code in this order.** `QuoteService`, `OrderService.placeOrder`, then in inventory
`OrderEventListener` and `ReservationService`, then back in order `InventoryEventListener`,
`OrderSagaService` and `OrderTimeoutJob`.

## The patterns, and the problem each one solves

| Pattern | Problem it solves | Where to look |
|---|---|---|
| **CQRS** (separate write and read) | MySQL is good at safe changes. Elasticsearch is good at search. We use each for what it does best. | The two services |
| **Outbox** | If we save to MySQL and then send to Kafka, a crash in between loses the event. So we save both in MySQL together. | `ProductEventService` |
| **CDC** (change data capture) | Something must move the outbox rows to Kafka. Debezium does it, so we write no code for it. | `infra/connect/product-outbox.json` |
| **Idempotent consumer** | Kafka can deliver an event twice. Products: we skip a version that is not newer. Orders and stock: we remember the event id in the `processed_event` table. | `ProductIndexService`, `ReservationService` |
| **Saga (choreography)** | An order changes two databases. Each service does its part, and an event undoes it if a later step fails. | `OrderSagaService`, `ReservationService` |
| **Idempotency key** | The customer clicks "Place order" twice. The browser sends the same key, so there is only one order. | `OrderService.placeOrder` |
| **Row lock** | Two customers buy the last item at the same moment. The second one waits, and then sees that it is gone. | `StockItemRepository.findAndLock` |
| **Retry and dead-letter topic** | One bad message must not block the others. After 5 tries it moves to a topic whose name ends with `-dlt`. | `KafkaErrorConfig` |
| **Optimistic locking** | Two admins edit the same product. The second one gets an error instead of overwriting the first. | `@Version` in `Product` |

## The event format: Avro

Events are sent in **Avro**, a small binary format. Every message must match a *schema*: a file that
lists the fields and their types. The schema is the contract between the applications.

1. The schema is `src/main/avro/ProductEvent.avsc`. Maven creates the `ProductEvent` Java class from it,
   so you will not find `ProductEvent.java` in `src`. If your IDE shows it in red, run
   `mvnw.cmd compile` in the service folder.
2. The write application turns the event into Avro bytes (`ProductEventService`) and saves them in the
   outbox. The first time, it also saves the schema in **Schema Registry**.
3. Debezium copies the bytes to Kafka without changing them.
4. The read application gets the schema from Schema Registry and turns the bytes back into a
   `ProductEvent` (`ProductEventListener`).

Each service has its own copy of the `.avsc` files it uses, because services do not share Java code.

**How to change the schema.** Add a new field *with a default value*, for example
`{ "name": "color", "type": "string", "default": "" }`, and copy the file to every service that uses it.
Never rename or remove a field that has no default value. Schema Registry refuses such a change,
because it would break the other application.

## Packages in each application

| Package | What is inside |
|---|---|
| `api` | Controllers, request and response classes, error answers |
| `application` | Services (the steps of each action) and repositories |
| `domain` | The main classes and business rules |
| `infrastructure` | Kafka listener, scheduled jobs, technical configuration |

**Read the product code in this order.** Write side: `ProductCommandController`, `ProductCommandService`,
`Product`, `ProductEventService`. Then read side: `ProductEventListener`, `ProductIndexService`,
`ProductSearchService`, `ProductQueryController`.

## Business rules

Products:

- A new product is a `DRAFT`. Customers cannot see it, so no event is sent.
- The status can only go `DRAFT` -> `PUBLISHED` -> `RETIRED`.
- The price must be above zero, and the SKU must be unique.
- A retired product cannot be changed, and it disappears from search.
- Every change must send the `version` the admin last saw.

Orders and stock:

- The server calculates every price and total. The customer pays the price in the quote.
- One quote can become only one order. A customer can buy 1 to 10 of each product.
- An order gets all of its items or none of them. Available stock can never go below zero.
- Allowed status changes: `PLACED` -> `STOCK_RESERVED`, and both can go to `CANCELLED`.
- A customer can see and cancel only their own orders.

## Tools you need

Install **JDK 25** and **Docker Desktop**. Set `JAVA_HOME` to the JDK 25 folder.
Maven is not needed, because each service has `mvnw.cmd`. Docker runs everything else:

| Tool | Why we need it | Address from Windows |
|---|---|---|
| MySQL | Write database | `localhost:3317` |
| Kafka | Carries the events | `localhost:19092` |
| Schema Registry | Stores the Avro schemas | `localhost:18081` |
| Debezium | Moves outbox rows to Kafka | `localhost:18083` |
| Elasticsearch | Read database | `localhost:9200` |

Some ports are different from the requirements document (3307, 9092, 8081, 8083), so this project
can run next to another project that already uses those ports.

## Run it the first time

Use the Windows Command Prompt, in this folder.

1. Create `infra\.env`, if you do not have it, and change the passwords:

       copy infra\.env.example infra\.env

2. Start the tools and wait until the command ends. `kafka-topics` shows `Exited (0)`. This is normal.

       scripts\start-infra.cmd

3. Start all applications. Four windows open. In each one, wait for the line with `Started`.

       scripts\start-apps.cmd

   To start only one, for example after you changed its code:

       scripts\run-service.cmd order-service

4. Connect Debezium. Do this once, when all four applications are running.
   You should see `HTTP 201` three times:

       scripts\register-connectors.cmd

Next time you need only steps 2 and 3. To stop, press Ctrl+C in each application window,
then run `scripts\stop-infra.cmd`. Your data is kept.

**If you already have data from Phase 1:** MySQL creates databases only the first time, so create the
new ones yourself before step 3:

    docker compose --project-directory infra exec mysql bash /docker-entrypoint-initdb.d/02-create-order-databases.sh

## Test the APIs in the browser (Swagger)

| Application | Swagger page |
|---|---|
| product-command-service | http://localhost:8101/swagger-ui.html |
| product-query-service | http://localhost:8102/swagger-ui.html |
| inventory-service | http://localhost:8104/swagger-ui.html |
| order-service | http://localhost:8105/swagger-ui.html |

Open a method, click **Try it out**, fill in the values and click **Execute**.

## Try it: products

1. Open http://localhost:8101/swagger-ui.html and call `POST /api/admin/products` with this body.
   Category 1 is Laptops.

   ```json
   {
     "sku": "LAP-1042",
     "name": "Arulon Book 14",
     "description": "A quiet 14-inch laptop that weighs 1.3 kg.",
     "brand": "Arulon",
     "categoryId": 1,
     "price": 57990,
     "attributes": { "Screen": "14 inch, 1920 x 1200", "Weight": "1.3 kg" }
   }
   ```

2. Open http://localhost:8102/api/search/products?q=laptop. The list is empty, because it is a draft.
3. Call `POST /api/admin/products/{id}/publish` with the `id` you received and `{ "version": 0 }`.
4. Search again. After a few seconds the laptop is there.
5. Call `PUT /api/admin/products/{id}/price` with `{ "version": 1, "price": 56990 }`, and search again.
6. Send the same request again. You get `409 STALE_VERSION`, because the version is now 2.

## Try it: orders

You need the published laptop from above. We use product id 1 here.

1. Add stock at http://localhost:8104/swagger-ui.html with `POST /api/admin/stock/1/adjustments`:
   `{ "change": 5, "reason": "NEW_DELIVERY" }`
2. Open http://localhost:8105/swagger-ui.html and call `POST /api/quotes`. Write `customer-1` in
   `X-Customer-Id`. There is no login yet, so this header says who the customer is.

   ```json
   {
     "items": [ { "productId": 1, "quantity": 1 } ],
     "address": {
       "fullName": "Test Customer", "mobile": "9876543210",
       "street": "1 Main Street", "city": "Chennai", "pinCode": "600001"
     }
   }
   ```

3. Call `POST /api/orders` with the same customer, any text as `Idempotency-Key`, and
   `{ "quoteId": "..." }`. The status is `PLACED`. Send it again: you get the same order.
4. Call `GET /api/orders/{id}`. After a few seconds the status is `STOCK_RESERVED`.
5. Look at http://localhost:8104/api/admin/stock: 4 available, 1 reserved.
6. Call `POST /api/orders/{id}/cancellation`. A few seconds later the stock is 5 again.

## If something does not work

| Problem | What to check |
|---|---|
| The application does not start | Read the first `Caused by` line in its window |
| A product is not in the search | Is it published? Is the `task` `RUNNING` at http://localhost:18083/connectors/product-outbox/status ? |
| An order stays `PLACED` | Is `inventory-service` running? Check `order-outbox` and `inventory-outbox` in the same way as above |
| Publish or "place order" returns error 500 and the log says `schema registry` | An application needs Schema Registry for its first event after a start. Is it running? http://localhost:18081/subjects |
| Everything is very slow | Other Docker projects may be using the computer. Check with `docker stats` |
| MySQL says `Access denied` after you changed `.env` | MySQL sets passwords only the first time. Delete all local data and start again: `docker compose --project-directory infra down -v` |

## Not ready yet

There is no login yet. The admin API is open, and anyone can write any customer id in the header.
All applications accept calls only from this computer. Payment comes next. Login, the API gateway, the
cart, emails, reviews and product photos come in later phases.
