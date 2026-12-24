-- One row for each time the AI model worked for a customer. We never change or delete a row.
-- The question and the answer are not here, because they can be private.
CREATE TABLE ai_usage (
    event_id       VARCHAR(36)    NOT NULL PRIMARY KEY, -- so an event that comes twice counts only once
    occurred_at    DATETIME(6)    NOT NULL,
    usage_day      DATE           NOT NULL, -- the day in India
    customer_id    VARCHAR(50)    NOT NULL,
    feature        VARCHAR(20)    NOT NULL,
    model          VARCHAR(100)   NOT NULL,
    prompt_version VARCHAR(50)    NOT NULL,
    input_tokens   BIGINT         NOT NULL,
    output_tokens  BIGINT         NOT NULL,
    rounds         INT            NOT NULL,
    duration_ms    BIGINT         NOT NULL,
    finished       BOOLEAN        NOT NULL,
    cost           DECIMAL(19, 6) NOT NULL, -- in rupees, with the prices of that moment
    INDEX idx_ai_usage_usage_day (usage_day)
);

-- Always exactly one row
CREATE TABLE ai_settings (
    id                  INT            NOT NULL PRIMARY KEY,
    assistant_on        BOOLEAN        NOT NULL,
    orders_on           BOOLEAN        NOT NULL,
    reviews_on          BOOLEAN        NOT NULL,
    buying_on           BOOLEAN        NOT NULL,
    tokens_per_customer BIGINT         NOT NULL, -- each day
    money_per_day       DECIMAL(19, 4) NOT NULL, -- for all customers together, in rupees
    input_price         DECIMAL(19, 4) NOT NULL, -- rupees for 1 million tokens
    output_price        DECIMAL(19, 4) NOT NULL,
    version             BIGINT         NOT NULL
);

-- Our model runs on our own computer, so a token costs nothing
INSERT INTO ai_settings VALUES (1, TRUE, TRUE, TRUE, TRUE, 100000, 500, 0, 0, 0);
