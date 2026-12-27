-- False: the admin retired the product, so customers cannot buy it any more. There can still be pieces in the warehouse
ALTER TABLE stock_items
    ADD COLUMN sold BOOLEAN NOT NULL DEFAULT TRUE;
