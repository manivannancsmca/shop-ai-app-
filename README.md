# Shop AI: Phase 1, Products

We build this shop one application at a time. Phase 1 has two Spring Boot applications:

| Application | Job | Port | Database |
|---|---|---|---|
| `product-command-service` | **Write**: admins create and change products | 8101 | MySQL |
| `product-query-service` | **Read**: customers search and view products | 8102 | Elasticsearch |

## How the two applications work together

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

## The patterns, and the problem each one solves

| Pattern | Problem it solves | Where to look |
|---|---|---|
| **CQRS** (separate write and read) | MySQL is good at safe changes. Elasticsearch is good at search. We use each for what it does best. | The two services |
| **Outbox** | If we save to MySQL and then send to Kafka, a crash in between loses the event. So we save both in MySQL together. | `ProductEventService` |
| **CDC** (change data capture) | Something must move the outbox rows to Kafka. Debezium does it, so we write no code for it. | `infra/connect/product-outbox.json` |
| **Idempotent consumer** | Kafka can deliver an event twice. We compare versions and skip an event that is not newer. | `ProductIndexService` |
| **Retry and dead-letter topic** | One bad message must not block the others. After 5 tries it moves to `product.events.v1-dlt`. | `KafkaErrorConfig` |
| **Optimistic locking** | Two admins edit the same product. The second one gets an error instead of overwriting the first. | `@Version` in `Product` |

## The event format: Avro

Events are sent in **Avro**, a small binary format. Every message must match a *schema*: a file that
lists the fields and their types. The schema is the contract between the two applications.

1. The schema is `src/main/avro/ProductEvent.avsc`. Maven creates the `ProductEvent` Java class from it,
   so you will not find `ProductEvent.java` in `src`. If your IDE shows it in red, run
   `mvnw.cmd compile` in the service folder.
2. The write application turns the event into Avro bytes (`ProductEventService`) and saves them in the
   outbox. The first time, it also saves the schema in **Schema Registry**.
3. Debezium copies the bytes to Kafka without changing them.
4. The read application gets the schema from Schema Registry and turns the bytes back into a
   `ProductEvent` (`ProductEventListener`).

Each service has its own copy of the `.avsc` file, because services do not share Java code.

**How to change the schema.** Add a new field *with a default value*, for example
`{ "name": "color", "type": "string", "default": "" }`, and copy the file to the other service.
Never rename or remove a field that has no default value. Schema Registry refuses such a change,
because it would break the other application.

## Packages in each application

| Package | What is inside |
|---|---|
| `api` | Controllers, request and response classes, error answers |
| `application` | Services (the steps of each action) and repositories |
| `domain` | The main classes and business rules |
| `infrastructure` | Kafka listener, scheduled jobs, technical configuration |

**Read the code in this order.** Write side: `ProductCommandController`, `ProductCommandService`,
`Product`, `ProductEventService`. Then read side: `ProductEventListener`, `ProductIndexService`,
`ProductSearchService`, `ProductQueryController`.

## Business rules

- A new product is a `DRAFT`. Customers cannot see it, so no event is sent.
- The status can only go `DRAFT` -> `PUBLISHED` -> `RETIRED`.
- The price must be above zero, and the SKU must be unique.
- A retired product cannot be changed, and it disappears from search.
- Every change must send the `version` the admin last saw.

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

2. Start the tools. `kafka-topics` shows `Exited (0)`. This is normal.

       scripts\start-infra.cmd

3. Start the write application. Wait for `Started ProductCommandApplication`.

       scripts\run-service.cmd product-command-service

4. In a second window, start the read application:

       scripts\run-service.cmd product-query-service

5. In a third window, connect Debezium. You do this only once:

       scripts\register-connectors.cmd

Next time you need only steps 2, 3 and 4. To stop, press Ctrl+C in each application window,
then run `scripts\stop-infra.cmd`. Your data is kept.

## Try it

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

## If something does not work

| Problem | What to check |
|---|---|
| The application does not start | Read the first `Caused by` line in its window |
| A product is not in the search | Is it published? Is the `task` `RUNNING` at http://localhost:18083/connectors/product-outbox/status ? |
| Publish returns error 500 and the log says `schema registry` | The write application needs Schema Registry for its first event after a start. Is it running? http://localhost:18081/subjects |
| Everything is very slow | Other Docker projects may be using the computer. Check with `docker stats` |
| MySQL says `Access denied` after you changed `.env` | MySQL sets passwords only the first time. Delete all local data and start again: `docker compose --project-directory infra down -v` |

## Not in this phase

There is no login yet, so the admin API is open. Both applications accept calls only from this
computer. Login, the API gateway, stock, reviews and product photos come in later phases.
