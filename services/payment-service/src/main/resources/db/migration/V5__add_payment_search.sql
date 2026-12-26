-- These payments changed, and their copy in Elasticsearch is old. PaymentIndexJob makes a new copy and deletes the row.
CREATE TABLE payment_search_queue (
    id         BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL
);

-- To find the payments of one customer fast, also with millions of rows
ALTER TABLE payments
    ADD INDEX idx_payments_customer (customer_id);
