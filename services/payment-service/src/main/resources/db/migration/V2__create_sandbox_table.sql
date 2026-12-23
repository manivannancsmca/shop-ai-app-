-- Belongs to the pretend payment provider (package "sandbox"), not to our shop
CREATE TABLE sandbox_payments (
    reference VARCHAR(36)    NOT NULL PRIMARY KEY,
    amount    DECIMAL(19, 4) NOT NULL,
    currency  VARCHAR(3)     NOT NULL,
    status    VARCHAR(20)    NOT NULL
);
