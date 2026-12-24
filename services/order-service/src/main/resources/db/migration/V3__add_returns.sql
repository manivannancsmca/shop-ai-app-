-- A customer sends a delivered product back
CREATE TABLE order_returns (
    id            BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT         NOT NULL,
    customer_id   VARCHAR(50)    NOT NULL,
    product_id    BIGINT         NOT NULL,
    product_name  VARCHAR(200)   NOT NULL,
    quantity      INT            NOT NULL,
    refund_amount DECIMAL(19, 4) NOT NULL,
    currency      VARCHAR(3)     NOT NULL,
    reason        VARCHAR(500)   NOT NULL, -- written by the customer
    status        VARCHAR(20)    NOT NULL,
    answer        VARCHAR(500)   NULL,     -- why the shop refused it
    requested_at  DATETIME(6)    NOT NULL,
    updated_at    DATETIME(6)    NOT NULL,
    version       BIGINT         NOT NULL,
    UNIQUE (order_id, product_id),         -- one return for each product of an order
    INDEX idx_order_returns_status (status),
    FOREIGN KEY (order_id) REFERENCES orders (id)
);
