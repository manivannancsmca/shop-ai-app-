-- The messages a customer sees in the shop
CREATE TABLE notifications (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id VARCHAR(50)  NOT NULL,
    title       VARCHAR(100) NOT NULL,
    text        VARCHAR(500) NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    read_at     DATETIME(6)  NULL, -- empty = not read yet
    INDEX idx_notifications_customer_id (customer_id)
);

-- Emails to send. We save no email address here. identity-service knows it.
CREATE TABLE emails (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id VARCHAR(50)  NOT NULL,
    subject     VARCHAR(100) NOT NULL,
    text        VARCHAR(500) NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    failed_tries INT         NOT NULL,
    next_try_at DATETIME(6)  NOT NULL,
    INDEX idx_emails_status_next_try_at (status, next_try_at)
);

-- Events we already handled
CREATE TABLE processed_event (
    event_id     VARCHAR(36) NOT NULL PRIMARY KEY,
    processed_at DATETIME(6) NOT NULL
);
