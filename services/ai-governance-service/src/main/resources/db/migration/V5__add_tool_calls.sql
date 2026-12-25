-- Every call of a tool by the AI: who, which tool, and did it work? Nobody can read the inputs here.
-- ExpiredTextJob deletes rows that are older than one year.
CREATE TABLE tool_calls (
    event_id      VARCHAR(36)  NOT NULL PRIMARY KEY, -- so an event that comes twice counts only once
    occurred_at   DATETIME(6)  NOT NULL,
    customer_id   VARCHAR(36)  NOT NULL,
    tool          VARCHAR(100) NOT NULL,
    result        VARCHAR(10)  NOT NULL, -- OK, FAILED or DENIED
    argument_hash VARCHAR(64)  NOT NULL, -- the same inputs always have the same hash
    duration_ms   BIGINT       NOT NULL,
    trace_id      VARCHAR(32)  NOT NULL, -- to find the call in Grafana. Empty if the monitoring was off
    INDEX idx_tool_calls_occurred_at (occurred_at)
);
