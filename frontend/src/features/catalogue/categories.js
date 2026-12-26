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

/**
 * How each category page looks. A new category needs an entry here too.
 * tone: the colour family (see the end of tokens.css). text: one sentence below the title.
 * goods: the drawings on the counter, names from productDrawings.jsx.
 */
export const CATEGORY_LOOKS = {
  "Fruits & Vegetables": { tone: "leaf", text: "Something fresh for every meal of the day.", goods: ["banana", "tomato", "apple"] },
  "Dairy & Eggs": { tone: "sky", text: "Milk, eggs and yogurt for breakfast and baking.", goods: ["milk", "egg", "yogurt"] },
  "Bakery": { tone: "orange", text: "Bread and rolls for breakfast and lunch boxes.", goods: ["bread", "roll"] },
  "Meat & Seafood": { tone: "grape", text: "Chicken and fish for your next curry or grill.", goods: ["chicken", "fish"] },
  "Pantry & Staples": { tone: "sun", text: "The basics that every kitchen needs.", goods: ["rice", "oil"] },
  "Snacks & Chocolates": { tone: "berry", text: "Something small between meals, sweet or salty.", goods: ["nuts", "chips", "chocolate"] },
  "Beverages": { tone: "sea", text: "Juice and soft drinks for the whole family.", goods: ["juice", "cola"] },
  "Household Essentials": { tone: "sky", text: "Soap and laundry liquid for a clean home.", goods: ["laundry", "soap"] },
};

/** encodeURIComponent is important here: without it, everything after "&" in "Dairy & Eggs" would be lost. */
export const categoryLink = (category) => `/search?category=${encodeURIComponent(category)}`;
