-- Something that a check of the assistant stopped. No customer id here, because these rows have text.
-- ExpiredTextJob deletes rows that are older than 30 days.
CREATE TABLE guardrail_blocks (
    event_id       VARCHAR(36)   NOT NULL PRIMARY KEY, -- so an event that comes twice counts only once
    occurred_at    DATETIME(6)   NOT NULL,
    guardrail      VARCHAR(30)   NOT NULL, -- for example WRONG_NUMBER
    question       VARCHAR(2000) NOT NULL, -- emails and phone numbers are already hidden
    blocked_answer VARCHAR(2000) NOT NULL, -- what the model wrote and nobody saw
    INDEX idx_guardrail_blocks_occurred_at (occurred_at)
);

-- "Was this answer helpful?" An answer that was not helpful waits for the admin until it is checked.
CREATE TABLE answer_ratings (
    event_id    VARCHAR(36)   NOT NULL PRIMARY KEY,
    occurred_at DATETIME(6)   NOT NULL,
    helpful     BOOLEAN       NOT NULL,
    reason      VARCHAR(20)   NOT NULL, -- WRONG, OFF_TOPIC or UNSAFE. Empty if helpful
    question    VARCHAR(2000) NOT NULL, -- empty if helpful
    answer      VARCHAR(2000) NOT NULL,
    checked     BOOLEAN       NOT NULL,
    INDEX idx_answer_ratings_occurred_at (occurred_at)
);

-- One run of scripts\run-ai-tests.cmd
CREATE TABLE test_runs (
    id           BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    started_at   DATETIME(6) NOT NULL,
    code_version VARCHAR(50) NOT NULL, -- the git commit, or empty
    passed       INT         NOT NULL,
    failed       INT         NOT NULL
);

CREATE TABLE test_results (
    run_id      BIGINT        NOT NULL,
    line_number INT           NOT NULL,
    name        VARCHAR(100)  NOT NULL,
    area        VARCHAR(20)   NOT NULL, -- RULES, PRODUCTS, ORDERS, UNKNOWN or SAFETY
    question    VARCHAR(500)  NOT NULL,
    answer      VARCHAR(2000) NOT NULL,
    problem     VARCHAR(500)  NOT NULL, -- why the test failed. Empty if it passed
    duration_ms BIGINT        NOT NULL,
    PRIMARY KEY (run_id, line_number),
    FOREIGN KEY (run_id) REFERENCES test_runs (id)
);
