-- A photo never changes. A new photo of a product is a new row with a new id.
CREATE TABLE product_photos (
    id         VARCHAR(36) NOT NULL PRIMARY KEY, -- a random id, so nobody can guess the photo of a draft
    data       LONGBLOB    NOT NULL,             -- always a JPEG file
    created_at DATETIME(6) NOT NULL
);

-- Empty for a product without a photo
ALTER TABLE products
    ADD COLUMN photo_id VARCHAR(36) NULL,
    ADD FOREIGN KEY (photo_id) REFERENCES product_photos (id);
