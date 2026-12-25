-- Questions that customers send to our team
CREATE TABLE support_requests (
    id           BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id  VARCHAR(50)   NOT NULL,
    text         VARCHAR(1000) NOT NULL,
    kadai_answer VARCHAR(2000) NULL, -- the answer of the AI that did not help, if there was one
    status       VARCHAR(20)   NOT NULL,
    answer       VARCHAR(1000) NULL, -- from our team
    created_at   DATETIME(6)   NOT NULL,
    answered_at  DATETIME(6)   NULL,
    version      BIGINT        NOT NULL,
    INDEX idx_support_requests_customer_id (customer_id),
    INDEX idx_support_requests_status (status)
);

-- An answer of our team can be longer than our own messages
ALTER TABLE notifications MODIFY text VARCHAR(1000) NOT NULL;
ALTER TABLE emails MODIFY text VARCHAR(1000) NOT NULL;
