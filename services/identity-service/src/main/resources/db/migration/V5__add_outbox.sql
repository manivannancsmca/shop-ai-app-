-- Events that wait for Kafka. Debezium reads this table
CREATE TABLE outbox_event (
    id             VARCHAR(36) NOT NULL PRIMARY KEY,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id   VARCHAR(50) NOT NULL,
    event_type     VARCHAR(50) NOT NULL,
    payload        LONGBLOB    NOT NULL, -- the event in Avro format
    created_at     DATETIME(6) NOT NULL,
    trace_parent   VARCHAR(55) NULL,     -- only for the monitoring, see CurrentTrace
    INDEX idx_outbox_created_at (created_at)
);
