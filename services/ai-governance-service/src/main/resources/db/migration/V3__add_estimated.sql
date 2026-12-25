-- TRUE if the customer stopped the answer. Then the tokens are only an estimate
ALTER TABLE ai_usage ADD COLUMN estimated BOOLEAN NOT NULL DEFAULT FALSE;
