-- Money for a returned product. It can be only a part of the payment, so it has its own row.
-- When a whole order is cancelled, the payment itself becomes REFUNDED and there is no row here.
CREATE TABLE refunds (
    id         BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT         NOT NULL,
    return_id  BIGINT         NOT NULL UNIQUE, -- one return is paid back only once
    reference  VARCHAR(36)    NOT NULL UNIQUE, -- our id for this refund at the provider
    amount     DECIMAL(19, 4) NOT NULL,
    status     VARCHAR(20)    NOT NULL,
    created_at DATETIME(6)    NOT NULL,
    INDEX idx_refunds_status (status),
    FOREIGN KEY (payment_id) REFERENCES payments (id)
);

-- Belongs to the pretend payment provider (package "sandbox"), not to our shop
CREATE TABLE sandbox_refunds (
    reference         VARCHAR(36)    NOT NULL PRIMARY KEY,
    payment_reference VARCHAR(36)    NOT NULL,
    amount            DECIMAL(19, 4) NOT NULL
);
