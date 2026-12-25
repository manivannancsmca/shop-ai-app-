-- Every event about an order: the ones we sent and the ones we received. So an admin sees what each service did.
-- Orders from before this table have no rows here.
CREATE TABLE saga_event (
    event_id    VARCHAR(36)  NOT NULL PRIMARY KEY,
    order_id    BIGINT       NOT NULL,
    service     VARCHAR(50)  NOT NULL, -- who sent the event
    event_type  VARCHAR(50)  NOT NULL,
    note        VARCHAR(500) NULL,
    return_id   BIGINT       NULL,     -- only if the event is about a returned product
    occurred_at DATETIME(6)  NOT NULL, -- when it happened in the other service
    saved_at    DATETIME(6)  NOT NULL, -- when we knew it. Much later means: order-service or Kafka was down
    INDEX idx_saga_event_order_id (order_id)
);
