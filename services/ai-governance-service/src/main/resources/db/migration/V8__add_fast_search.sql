-- The search of the admin reads only search_text: small letters without accents, see SearchText.java.
-- V9 fills it for the old rows. VARBINARY, because MySQL compares bytes much faster than letters.
ALTER TABLE guardrail_blocks ADD COLUMN search_text VARBINARY(16000) NOT NULL DEFAULT '';

ALTER TABLE picked_answers
    ADD COLUMN search_text VARBINARY(16000) NOT NULL DEFAULT '',
    ADD INDEX idx_picked_answers_good (good, occurred_at);

-- This index has everything that the search needs, so MySQL does not read the table itself
ALTER TABLE tool_calls
    ADD COLUMN search_text VARBINARY(1000) NOT NULL DEFAULT '',
    ADD INDEX idx_tool_calls_search (occurred_at, result, customer_id, search_text),
    DROP INDEX idx_tool_calls_occurred_at;
