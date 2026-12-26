-- Pieces that arrived, but nobody can buy them. Older returns get 0, because all their pieces went back into the stock
ALTER TABLE order_returns
    ADD COLUMN damaged_quantity INT NOT NULL DEFAULT 0;
