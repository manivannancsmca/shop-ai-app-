-- A code that makes an order cheaper
CREATE TABLE coupons (
    id            BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code          VARCHAR(20)    NOT NULL UNIQUE, -- always in capital letters
    percent       INT            NOT NULL,
    minimum_total DECIMAL(19, 4) NOT NULL,        -- the products must cost at least this much
    max_uses      INT            NOT NULL,        -- for all customers together
    last_day      DATE           NOT NULL,        -- valid until the end of this day in India
    active        BOOLEAN        NOT NULL,
    version       BIGINT         NOT NULL
);

-- The total is already the lower one. Old quotes and orders have no coupon.
ALTER TABLE quotes
    ADD COLUMN coupon_code VARCHAR(20)    NULL,
    ADD COLUMN discount    DECIMAL(19, 4) NOT NULL DEFAULT 0;

ALTER TABLE orders
    ADD COLUMN coupon_code VARCHAR(20)    NULL,
    ADD COLUMN discount    DECIMAL(19, 4) NOT NULL DEFAULT 0,
    ADD INDEX idx_orders_coupon_code (coupon_code);
