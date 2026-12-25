-- Messages from the dead-letter topics: a service tried them 5 times and gave up.
-- FailedMessageCleanupJob deletes rows that are older than 30 days.
CREATE TABLE failed_messages (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    dead_letter_topic VARCHAR(100) NOT NULL, -- this and the next two are the place in Kafka
    partition_number  INT          NOT NULL,
    message_offset    BIGINT       NOT NULL,
    topic             VARCHAR(100) NOT NULL, -- where the message was before, for example order.events.v1
    message_key       VARCHAR(100) NULL,     -- for example the order id
    payload           LONGBLOB     NOT NULL, -- the message, exactly as it was
    event_type        VARCHAR(100) NOT NULL, -- for example OrderPlaced
    service           VARCHAR(100) NOT NULL, -- who could not handle it
    problem           VARCHAR(500) NOT NULL,
    failed_at         DATETIME(6)  NOT NULL,
    status            VARCHAR(20)  NOT NULL,
    version           BIGINT       NOT NULL,
    UNIQUE (dead_letter_topic, partition_number, message_offset), -- Kafka can deliver a message twice
    INDEX idx_failed_messages_status (status)
);
