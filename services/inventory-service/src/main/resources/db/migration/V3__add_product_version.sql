-- The version of the product that gave us the name. An older event must not bring an old name back
ALTER TABLE stock_items
    ADD COLUMN product_version BIGINT NOT NULL DEFAULT -1;
