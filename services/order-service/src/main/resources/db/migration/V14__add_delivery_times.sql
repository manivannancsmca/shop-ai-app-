-- When our own team can bring orders. Each big city has its own times
CREATE TABLE delivery_windows (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    city       VARCHAR(20) NOT NULL,
    start_hour INT         NOT NULL, -- 10 means 10 am in India
    end_hour   INT         NOT NULL,
    weekdays   VARCHAR(7)  NOT NULL, -- 1 is Monday, so 156 means Monday, Friday and Saturday
    max_orders INT         NOT NULL, -- on each day
    active     BOOLEAN     NOT NULL,
    version    BIGINT      NOT NULL,
    INDEX idx_delivery_windows_city (city)
);

-- For example public holidays
CREATE TABLE delivery_closed_days (
    closed_day DATE NOT NULL PRIMARY KEY
);

-- Empty for the normal delivery with a courier. The hours are copied, like the price
ALTER TABLE quotes
    ADD COLUMN delivery_window_id  BIGINT NULL,
    ADD COLUMN delivery_day        DATE   NULL,
    ADD COLUMN delivery_start_hour INT    NULL,
    ADD COLUMN delivery_end_hour   INT    NULL;

ALTER TABLE orders
    ADD COLUMN delivery_window_id  BIGINT NULL,
    ADD COLUMN delivery_day        DATE   NULL,
    ADD COLUMN delivery_start_hour INT    NULL,
    ADD COLUMN delivery_end_hour   INT    NULL,
    ADD INDEX idx_orders_delivery (delivery_day, delivery_window_id);
