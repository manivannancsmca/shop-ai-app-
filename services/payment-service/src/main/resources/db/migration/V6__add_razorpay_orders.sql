-- Which order at Razorpay belongs to which payment? A payment without a row here was made
-- with the pretend provider, or the customer did not click "Pay" yet.
CREATE TABLE razorpay_orders (
    reference         VARCHAR(36) NOT NULL PRIMARY KEY, -- the reference in the table payments
    razorpay_order_id VARCHAR(40) NOT NULL UNIQUE
);
