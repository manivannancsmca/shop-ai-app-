-- A coupon can be for the products of one category only
ALTER TABLE coupons
    ADD COLUMN category VARCHAR(100) NULL; -- no category: for all products, like all coupons before

-- Each product remembers if the coupon made it cheaper. A return needs this to pay back the right amount.
ALTER TABLE quote_items ADD COLUMN coupon_applies BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE order_items ADD COLUMN coupon_applies BOOLEAN NOT NULL DEFAULT FALSE;

-- The coupons before were for all products
UPDATE quote_items JOIN quotes ON quotes.id = quote_items.quote_id
SET quote_items.coupon_applies = TRUE WHERE quotes.coupon_code IS NOT NULL;
UPDATE order_items JOIN orders ON orders.id = order_items.order_id
SET order_items.coupon_applies = TRUE WHERE orders.coupon_code IS NOT NULL;
