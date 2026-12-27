-- A customer can write back after our answer. Each new message is a question too, and knows the first one.
ALTER TABLE support_requests
    ADD COLUMN first_id BIGINT NULL, -- empty for the first question of a conversation
    ADD INDEX idx_support_requests_first_id (first_id);
