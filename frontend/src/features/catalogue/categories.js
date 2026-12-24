/** The same names as in the categories table of product-command-service (see V5__change_to_grocery_categories.sql). */
export const CATEGORIES = [
  "Fruits & Vegetables",
  "Dairy & Eggs",
  "Bakery",
  "Meat & Seafood",
  "Pantry & Staples",
  "Snacks & Chocolates",
  "Beverages",
  "Household Essentials",
];

/** encodeURIComponent is important here: without it, everything after "&" in "Dairy & Eggs" would be lost. */
export const categoryLink = (category) => `/search?category=${encodeURIComponent(category)}`;
