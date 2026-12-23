CREATE TABLE categories (
    id   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

-- The categories from the shop menu
INSERT INTO categories (name) VALUES
    ('Laptops'), ('Phones'), ('Audio'), ('Monitors'), ('Keyboards and mice'), ('Chargers and hubs');

CREATE TABLE products (
    id          BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sku         VARCHAR(50)    NOT NULL UNIQUE,
    name        VARCHAR(200)   NOT NULL,
    description VARCHAR(2000)  NOT NULL,
    brand       VARCHAR(100)   NOT NULL,
    category_id BIGINT         NOT NULL,
    price       DECIMAL(19, 4) NOT NULL,
    currency    VARCHAR(3)     NOT NULL,
    status      VARCHAR(20)    NOT NULL,
    version     BIGINT         NOT NULL,
    FOREIGN KEY (category_id) REFERENCES categories (id)
);

-- Specifications, for example: Weight = 1.3 kg
CREATE TABLE product_attributes (
    product_id BIGINT       NOT NULL,
    name       VARCHAR(100) NOT NULL,
    value      VARCHAR(500) NOT NULL,
    PRIMARY KEY (product_id, name),
    FOREIGN KEY (product_id) REFERENCES products (id)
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
