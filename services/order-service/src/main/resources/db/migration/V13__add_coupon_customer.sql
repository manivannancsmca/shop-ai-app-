ALTER TABLE coupons
    ADD COLUMN customer_id VARCHAR(50) NULL; -- no customer: for everybody, like all coupons before
