-- More photos of a product, for example its back side. The main photo stays in products.photo_id.
CREATE TABLE extra_photos (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY, -- also the order on the product page
    product_id BIGINT      NOT NULL,
    photo_id   VARCHAR(36) NOT NULL UNIQUE,
    FOREIGN KEY (product_id) REFERENCES products (id),
    FOREIGN KEY (photo_id) REFERENCES product_photos (id)
);
