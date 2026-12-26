-- A coupon has a percent or an amount in rupees, never both
ALTER TABLE coupons
    MODIFY COLUMN percent INT NULL,
    ADD COLUMN amount    DECIMAL(19, 4) NULL,
    ADD COLUMN first_day DATE           NULL; -- no day: valid at once, like all coupons before
