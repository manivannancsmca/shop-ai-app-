-- Kadai sells groceries now. The website has the same names in categories.js
INSERT INTO categories (name) VALUES
    ('Fruits & Vegetables'), ('Dairy & Eggs'), ('Bakery'), ('Meat & Seafood'),
    ('Pantry & Staples'), ('Snacks & Chocolates'), ('Beverages'), ('Household Essentials');

-- The old categories go away. One that still has products must stay, because the products need it
DELETE FROM categories
WHERE name IN ('Laptops', 'Phones', 'Audio', 'Monitors', 'Keyboards and mice', 'Chargers and hubs')
  AND id NOT IN (SELECT category_id FROM products);
