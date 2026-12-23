-- One payment per order
CREATE TABLE payments (
    id          BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id    BIGINT         NOT NULL UNIQUE,
    customer_id VARCHAR(50)    NOT NULL,
    reference   VARCHAR(36)    NOT NULL UNIQUE, -- our id for this payment at the provider
    amount      DECIMAL(19, 4) NOT NULL,
    currency    VARCHAR(3)     NOT NULL,
    status      VARCHAR(20)    NOT NULL,
    started_at  DATETIME(6),                    -- when the customer opened the payment page
    INDEX idx_payments_status (status)
);

-- Events and webhooks we already handled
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
