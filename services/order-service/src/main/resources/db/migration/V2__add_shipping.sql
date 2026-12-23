-- Empty until the order is shipped
ALTER TABLE orders
    ADD COLUMN courier         VARCHAR(50) NULL,
    ADD COLUMN tracking_number VARCHAR(50) NULL;
