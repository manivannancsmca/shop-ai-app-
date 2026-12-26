-- Like the index at the end of a book, see WordIndex.java: one table has every word once, and another one says which
-- rows have it. If a row is deleted, its hits go too. The next migration fills these tables for the old rows.

-- The new indexes have everything that the search needs, so it does not read the long texts
ALTER TABLE reviews
    ADD INDEX idx_reviews_newest (updated_at, id, status, product_id),
    ADD INDEX idx_reviews_number (id, updated_at, status, product_id),
    ADD INDEX idx_reviews_status_newest (status, updated_at, id, product_id),
    DROP INDEX idx_reviews_status,
    DROP INDEX idx_reviews_updated_at;

CREATE TABLE review_words (
    id   BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    word VARBINARY(3000) NOT NULL UNIQUE -- small letters without accents
);

CREATE TABLE review_hits (
    word_id BIGINT NOT NULL,
    row_no  BIGINT NOT NULL,
    PRIMARY KEY (word_id, row_no),
    INDEX row_no (row_no),
    FOREIGN KEY (word_id) REFERENCES review_words (id),
    FOREIGN KEY (row_no) REFERENCES reviews (id) ON DELETE CASCADE
);

CREATE TABLE review_product_hits (
    word_id BIGINT NOT NULL,
    row_no  BIGINT NOT NULL,
    PRIMARY KEY (word_id, row_no),
    INDEX row_no (row_no),
    FOREIGN KEY (word_id) REFERENCES review_words (id),
    FOREIGN KEY (row_no) REFERENCES products (id) ON DELETE CASCADE
);
