-- An admin can block a customer
ALTER TABLE users
    ADD COLUMN created_at   DATETIME(6)  NULL, -- NULL: the account is older than this column
    ADD COLUMN blocked_at   DATETIME(6)  NULL, -- NULL: not blocked
    ADD COLUMN block_reason VARCHAR(300) NULL, -- only admins can read it
    ADD COLUMN version      BIGINT       NOT NULL DEFAULT 0;
