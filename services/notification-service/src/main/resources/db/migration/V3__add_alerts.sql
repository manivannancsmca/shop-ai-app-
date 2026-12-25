-- Problems that an admin must know about. ended_at is empty as long as the problem is there
CREATE TABLE alerts (
    id           BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    kind         VARCHAR(30)   NOT NULL, -- for example STUCK_ORDERS
    text         VARCHAR(1000) NOT NULL,
    started_at   DATETIME(6)   NOT NULL,
    last_sent_at DATETIME(6)   NOT NULL, -- the last email about it
    ended_at     DATETIME(6)   NULL,
    INDEX idx_alerts_kind_ended_at (kind, ended_at)
);
