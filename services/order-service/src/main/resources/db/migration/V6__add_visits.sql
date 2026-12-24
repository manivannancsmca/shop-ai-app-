-- How many visits the shop had on each day. Only numbers: nobody can see from this who was here.
-- step:   VISIT, PRODUCT_VIEW or ADD_TO_CART
-- source: where the visit came from, for example SEARCH
CREATE TABLE daily_visits (
    visit_day DATE        NOT NULL,
    step      VARCHAR(20) NOT NULL,
    source    VARCHAR(20) NOT NULL,
    total     BIGINT      NOT NULL,
    PRIMARY KEY (visit_day, step, source)
);

-- The sales report reads the orders of some days
CREATE INDEX idx_orders_placed_at ON orders (placed_at);
