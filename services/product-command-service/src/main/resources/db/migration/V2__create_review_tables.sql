-- Who received which product. Only these customers can write a review.
-- The rows come from the OrderDelivered events of order-service.
CREATE TABLE verified_purchases (
    id           BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id  VARCHAR(50) NOT NULL,
    product_id   BIGINT      NOT NULL,
    delivered_at DATETIME(6) NOT NULL,
    UNIQUE (customer_id, product_id)
);

CREATE TABLE reviews (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id  BIGINT        NOT NULL,
    customer_id VARCHAR(50)   NOT NULL,
    rating      INT           NOT NULL, -- 1 to 5 stars
    text        VARCHAR(2000) NOT NULL,
    status      VARCHAR(20)   NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    updated_at  DATETIME(6)   NOT NULL,
    version     BIGINT        NOT NULL,
    UNIQUE (product_id, customer_id), -- one review per customer and product
    FOREIGN KEY (product_id) REFERENCES products (id)
);
