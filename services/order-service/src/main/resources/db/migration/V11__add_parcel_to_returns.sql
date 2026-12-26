-- The customer can tell us how the parcel comes back. Both stay empty if they do not
ALTER TABLE order_returns
    ADD COLUMN courier         VARCHAR(50) NULL,
    ADD COLUMN tracking_number VARCHAR(50) NULL;
