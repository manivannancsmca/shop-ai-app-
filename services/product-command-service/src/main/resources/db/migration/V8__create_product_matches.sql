-- Two products that go well together, for example bread and eggs. It is true in both directions, so there is
-- only one row for each pair, and the smaller id is always first.
CREATE TABLE product_matches (
    id         BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    first_id   BIGINT NOT NULL,
    second_id  BIGINT NOT NULL,
    UNIQUE (first_id, second_id),
    FOREIGN KEY (first_id) REFERENCES products (id),
    FOREIGN KEY (second_id) REFERENCES products (id)
);
