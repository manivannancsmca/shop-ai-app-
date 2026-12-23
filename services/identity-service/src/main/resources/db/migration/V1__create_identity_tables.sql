CREATE TABLE users (
    id            VARCHAR(36)  NOT NULL PRIMARY KEY,
    email         VARCHAR(200) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL, -- never the password itself
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL
);

-- Keeps a customer logged in. One login = one session_id, with a new row at each refresh.
CREATE TABLE refresh_tokens (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    VARCHAR(36) NOT NULL,
    session_id VARCHAR(36) NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE, -- never the token itself
    used       BOOLEAN     NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    INDEX idx_refresh_tokens_session_id (session_id),
    INDEX idx_refresh_tokens_expires_at (expires_at),
    FOREIGN KEY (user_id) REFERENCES users (id)
);
