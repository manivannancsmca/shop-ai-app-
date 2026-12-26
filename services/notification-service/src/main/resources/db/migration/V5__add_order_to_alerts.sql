-- Only for an alert about one order, for example PAID_TOO_LATE
ALTER TABLE alerts ADD COLUMN order_id BIGINT NULL;
