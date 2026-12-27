-- The admin wants to see which orders hold a product. Without this, MySQL reads all old orders of the product too
CREATE INDEX idx_reservations_product_status ON reservations (product_id, status);
