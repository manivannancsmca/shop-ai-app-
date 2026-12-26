-- The search of the admin reads only these two columns: small letters without accents, see SearchText.java.
-- V7 fills them for the old rows. VARBINARY, because MySQL compares bytes much faster than letters.
ALTER TABLE reviews
    ADD COLUMN search_text  VARBINARY(16000) NOT NULL DEFAULT '',
    ADD COLUMN product_text VARBINARY(1100)  NOT NULL DEFAULT '', -- name and SKU, so the search needs no join
    ADD INDEX idx_reviews_updated_at (updated_at),
    ADD INDEX idx_reviews_status (status, updated_at);
