-- For the link in the email to a new address
CREATE TABLE email_change_tokens (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    VARCHAR(36)  NOT NULL,
    new_email  VARCHAR(200) NOT NULL,
    token_hash VARCHAR(64)  NOT NULL UNIQUE, -- never the token itself
    created_at DATETIME(6)  NOT NULL,
    expires_at DATETIME(6)  NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users (id)
);
