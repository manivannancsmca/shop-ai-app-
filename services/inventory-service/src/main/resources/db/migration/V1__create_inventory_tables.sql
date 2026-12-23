-- One row per product
CREATE TABLE stock_items (
    product_id BIGINT       NOT NULL PRIMARY KEY,
    sku        VARCHAR(50)  NOT NULL,
    name       VARCHAR(200) NOT NULL,
    available  INT          NOT NULL, -- can still be sold
    reserved   INT          NOT NULL, -- belongs to orders that are not shipped yet
    CHECK (available >= 0),
    CHECK (reserved >= 0)
);

-- Every change an admin made, with the reason
CREATE TABLE stock_movements (
    id              BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id      BIGINT      NOT NULL,
    quantity_change INT         NOT NULL,
    reason          VARCHAR(30) NOT NULL,
    created_at      DATETIME(6) NOT NULL,
    FOREIGN KEY (product_id) REFERENCES stock_items (product_id)
);

-- Which order holds how many items
CREATE TABLE reservations (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id   BIGINT      NOT NULL,
    product_id BIGINT      NOT NULL,
    quantity   INT         NOT NULL,
    status     VARCHAR(20) NOT NULL,
    UNIQUE (order_id, product_id),
    FOREIGN KEY (product_id) REFERENCES stock_items (product_id)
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
