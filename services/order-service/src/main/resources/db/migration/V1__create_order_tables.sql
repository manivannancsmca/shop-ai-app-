-- A quote is a price offer. The customer has 15 minutes to turn it into an order.
CREATE TABLE quotes (
    id          VARCHAR(36)    NOT NULL PRIMARY KEY,
    customer_id VARCHAR(50)    NOT NULL,
    total       DECIMAL(19, 4) NOT NULL,
    currency    VARCHAR(3)     NOT NULL,
    expires_at  DATETIME(6)    NOT NULL,
    full_name   VARCHAR(100)   NOT NULL,
    mobile      VARCHAR(10)    NOT NULL,
    street      VARCHAR(300)   NOT NULL,
    city        VARCHAR(100)   NOT NULL,
    pin_code    VARCHAR(6)     NOT NULL
);

CREATE TABLE quote_items (
    quote_id    VARCHAR(36)    NOT NULL,
    line_number INT            NOT NULL,
    product_id  BIGINT         NOT NULL,
    sku         VARCHAR(50)    NOT NULL,
    name        VARCHAR(200)   NOT NULL,
    price       DECIMAL(19, 4) NOT NULL,
    quantity    INT            NOT NULL,
    PRIMARY KEY (quote_id, line_number),
    FOREIGN KEY (quote_id) REFERENCES quotes (id)
);

CREATE TABLE orders (
    id              BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    quote_id        VARCHAR(36)    NOT NULL UNIQUE, -- one quote can become only one order
    customer_id     VARCHAR(50)    NOT NULL,
    idempotency_key VARCHAR(100)   NOT NULL,
    total           DECIMAL(19, 4) NOT NULL,
    currency        VARCHAR(3)     NOT NULL,
    status          VARCHAR(20)    NOT NULL,
    placed_at       DATETIME(6)    NOT NULL,
    full_name       VARCHAR(100)   NOT NULL,
    mobile          VARCHAR(10)    NOT NULL,
    street          VARCHAR(300)   NOT NULL,
    city            VARCHAR(100)   NOT NULL,
    pin_code        VARCHAR(6)     NOT NULL,
    version         BIGINT         NOT NULL,
    UNIQUE (customer_id, idempotency_key),
    INDEX idx_orders_status_placed_at (status, placed_at)
) AUTO_INCREMENT = 10001;

-- The name and price are copied, so a later price change does not change old orders
CREATE TABLE order_items (
    order_id    BIGINT         NOT NULL,
    line_number INT            NOT NULL,
    product_id  BIGINT         NOT NULL,
    sku         VARCHAR(50)    NOT NULL,
    name        VARCHAR(200)   NOT NULL,
    price       DECIMAL(19, 4) NOT NULL,
    quantity    INT            NOT NULL,
    PRIMARY KEY (order_id, line_number),
    FOREIGN KEY (order_id) REFERENCES orders (id)
);

-- For the progress list on the "Track order" screen
CREATE TABLE order_status_history (
    order_id    BIGINT       NOT NULL,
    line_number INT          NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    note        VARCHAR(300) NOT NULL,
    changed_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (order_id, line_number),
    FOREIGN KEY (order_id) REFERENCES orders (id)
);

-- Events we already handled
CREATE TABLE processed_event (
    event_id     VARCHAR(36) NOT NULL PRIMARY KEY,
    processed_at DATETIME(6) NOT NULL
);

-- Outbox pattern: events wait here until Debezium sends them to Kafka
CREATE TABLE outbox_event (
    id             VARCHAR(36) NOT NULL PRIMARY KEY,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id   VARCHAR(50) NOT NULL,
    event_type     VARCHAR(50) NOT NULL,
    payload        LONGBLOB    NOT NULL, -- the event in Avro format
    created_at     DATETIME(6) NOT NULL,
    INDEX idx_outbox_created_at (created_at)
);
