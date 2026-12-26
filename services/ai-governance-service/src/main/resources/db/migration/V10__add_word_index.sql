-- Like the index at the end of a book, see WordIndex.java: one table has every word once, and another one says which
-- rows have it. If a row is deleted, its hits go too. The next migration fills these tables for the old rows.

-- number: a short number for every row, because the event id would need much more space in the word index.
-- The old rows get it in the order of their time, like the new rows. So rows of the same time are close together
-- on the disk, and the search reads much less.
-- The new indexes have everything that the search needs, so it does not read the long texts. The first two columns
-- of "newest" are the order of the list, so MySQL does not sort. The other ones are for the tabs of the list.

ALTER TABLE guardrail_blocks ADD COLUMN number BIGINT NULL;
UPDATE guardrail_blocks t
    JOIN (SELECT event_id, ROW_NUMBER() OVER (ORDER BY occurred_at, event_id) AS n FROM guardrail_blocks) numbers
        ON numbers.event_id = t.event_id
SET t.number = numbers.n;
ALTER TABLE guardrail_blocks
    MODIFY COLUMN number BIGINT NOT NULL AUTO_INCREMENT UNIQUE,
    ADD INDEX idx_guardrail_blocks_newest (occurred_at, event_id, guardrail, number),
    ADD INDEX idx_guardrail_blocks_guardrail (guardrail, occurred_at, event_id, number),
    ADD INDEX idx_guardrail_blocks_number (number, occurred_at, guardrail),
    DROP INDEX idx_guardrail_blocks_occurred_at;

ALTER TABLE picked_answers ADD COLUMN number BIGINT NULL;
UPDATE picked_answers t
    JOIN (SELECT event_id, ROW_NUMBER() OVER (ORDER BY occurred_at, event_id) AS n FROM picked_answers) numbers
        ON numbers.event_id = t.event_id
SET t.number = numbers.n;
ALTER TABLE picked_answers
    MODIFY COLUMN number BIGINT NOT NULL AUTO_INCREMENT UNIQUE,
    ADD INDEX idx_picked_answers_newest (occurred_at, event_id, good, number),
    ADD INDEX idx_picked_answers_decision (good, occurred_at, event_id, number),
    ADD INDEX idx_picked_answers_number (number, occurred_at, good),
    DROP INDEX idx_picked_answers_good,
    DROP INDEX idx_picked_answers_occurred_at;

ALTER TABLE tool_calls ADD COLUMN number BIGINT NULL;
UPDATE tool_calls t
    JOIN (SELECT event_id, ROW_NUMBER() OVER (ORDER BY occurred_at, event_id) AS n FROM tool_calls) numbers
        ON numbers.event_id = t.event_id
SET t.number = numbers.n;
ALTER TABLE tool_calls
    MODIFY COLUMN number BIGINT NOT NULL AUTO_INCREMENT UNIQUE,
    ADD INDEX idx_tool_calls_newest (occurred_at, event_id, result, customer_id, search_text, number),
    ADD INDEX idx_tool_calls_result (result, occurred_at, event_id, customer_id, number),
    ADD INDEX idx_tool_calls_customer (customer_id, occurred_at, event_id, result, number),
    ADD INDEX idx_tool_calls_number (number, occurred_at, result, customer_id),
    DROP INDEX idx_tool_calls_search;

CREATE TABLE block_words (
    id   BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    word VARBINARY(3000) NOT NULL UNIQUE -- small letters without accents
);

CREATE TABLE block_hits (
    word_id BIGINT NOT NULL,
    row_no  BIGINT NOT NULL,
    PRIMARY KEY (word_id, row_no),
    INDEX row_no (row_no),
    FOREIGN KEY (word_id) REFERENCES block_words (id),
    FOREIGN KEY (row_no) REFERENCES guardrail_blocks (number) ON DELETE CASCADE
);

CREATE TABLE picked_answer_words (
    id   BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    word VARBINARY(3000) NOT NULL UNIQUE -- small letters without accents
);

CREATE TABLE picked_answer_hits (
    word_id BIGINT NOT NULL,
    row_no  BIGINT NOT NULL,
    PRIMARY KEY (word_id, row_no),
    INDEX row_no (row_no),
    FOREIGN KEY (word_id) REFERENCES picked_answer_words (id),
    FOREIGN KEY (row_no) REFERENCES picked_answers (number) ON DELETE CASCADE
);

CREATE TABLE tool_call_words (
    id   BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    word VARBINARY(3000) NOT NULL UNIQUE -- small letters without accents
);

CREATE TABLE tool_call_hits (
    word_id BIGINT NOT NULL,
    row_no  BIGINT NOT NULL,
    PRIMARY KEY (word_id, row_no),
    INDEX row_no (row_no),
    FOREIGN KEY (word_id) REFERENCES tool_call_words (id),
    FOREIGN KEY (row_no) REFERENCES tool_calls (number) ON DELETE CASCADE
);
