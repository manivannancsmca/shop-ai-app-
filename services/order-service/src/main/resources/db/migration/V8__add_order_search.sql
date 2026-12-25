-- The words of an order, for the search in the admin area: name, mobile, city, PIN code and products.
-- Every word starts with "w_". Without it, MySQL would leave out words with 1 or 2 letters ("Om") and
-- common words ("will"). OrderWords.java writes new rows in the same way.
-- These words never change. A full-text index gets slower with every change, until somebody cleans it up.
-- So the tracking number, which comes later, has its own index.
ALTER TABLE orders
    ADD COLUMN search_text TEXT NULL,
    ADD INDEX idx_orders_tracking_number (tracking_number);

SET SESSION group_concat_max_len = 60000;

UPDATE orders o
SET search_text = LEFT(CONCAT('w_', REGEXP_REPLACE(
        LOWER(CONCAT_WS(' ', o.full_name, o.mobile, o.city, o.pin_code,
                        (SELECT GROUP_CONCAT(i.name, ' ', i.sku ORDER BY i.line_number SEPARATOR ' ')
                         FROM order_items i WHERE i.order_id = o.id))),
        '[^\\p{L}\\p{M}\\p{N}]+', ' w_')), 15000);

ALTER TABLE orders
    MODIFY COLUMN search_text TEXT NOT NULL,
    ADD FULLTEXT INDEX idx_orders_search_text (search_text);
