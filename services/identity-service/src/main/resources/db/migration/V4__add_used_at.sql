-- When was the refresh token used? A browser can send it again a moment later, see AuthService.refresh
ALTER TABLE refresh_tokens
    ADD COLUMN used_at DATETIME(6) NULL; -- NULL: not used, or used before we had this column
