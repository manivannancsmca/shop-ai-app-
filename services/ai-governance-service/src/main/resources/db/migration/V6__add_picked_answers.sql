-- Answers that the assistant picked by chance. A person reads them and says if they are good.
-- No customer id here, because these rows have text. ExpiredTextJob deletes rows that are older than 30 days.
CREATE TABLE picked_answers (
    event_id    VARCHAR(36)   NOT NULL PRIMARY KEY, -- so an event that comes twice counts only once
    occurred_at DATETIME(6)   NOT NULL,
    question    VARCHAR(2000) NOT NULL, -- emails, phone numbers and order numbers are already hidden
    answer      VARCHAR(2000) NOT NULL,
    good        BOOLEAN       NULL,     -- empty until an admin decides
    INDEX idx_picked_answers_occurred_at (occurred_at)
);
