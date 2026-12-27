/**
 * The first categories of the shop, in the order that customers see. The same names as in the categories table of
 * product-command-service (see V5__change_to_grocery_categories.sql and V12__add_more_categories.sql).
 * An admin can add more of them, see addNewCategories.
 */
export const CATEGORIES = [
  "Fruits & Vegetables",
  "Dairy & Eggs",
  "Bakery",
  "Meat & Seafood",
  "Pantry & Staples",
  "Snacks & Chocolates",
  "Beverages",
  "Household Essentials",
  "Frozen Food",
  "Breakfast & Cereals",
  "Spices & Masala",
  "Pulses & Beans",
  "Flour & Sugar",
  "Noodles & Pasta",
  "Sauces & Spreads",
  "Pickles & Chutneys",
  "Biscuits & Cookies",
  "Indian Sweets",
  "Tea & Coffee",
  "Dry Fruits & Seeds",
  "Ready to Eat",
  "Ice Cream & Desserts",
  "Baby Care",
  "Pet Care",
  "Personal Care",
  "Kitchen & Dining",
  "Paper & Party",
  "Puja & Festival",
];

/** The header, the start page and the footer have no space for all categories. All of them are on /categories. */
export const MAIN_CATEGORIES = CATEGORIES.slice(0, 8);

/**
 * How each category page looks. A category from an admin has no entry here, see getCategoryLook.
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
  "Frozen Food": { tone: "sky", text: "Ready in the freezer when there is no time to cook.", goods: ["peas"] },
  "Breakfast & Cereals": { tone: "sun", text: "A good start, from corn flakes to idli.", goods: ["cereal"] },
  "Spices & Masala": { tone: "orange", text: "The taste and the smell of every curry.", goods: ["masala"] },
  "Pulses & Beans": { tone: "leaf", text: "Lentils and beans for dal, sambar and chole.", goods: ["dal"] },
  "Flour & Sugar": { tone: "sun", text: "For chapatis, sweets and cakes.", goods: ["flour"] },
  "Noodles & Pasta": { tone: "berry", text: "Quick dinners that children like too.", goods: ["noodle"] },
  "Sauces & Spreads": { tone: "orange", text: "For snacks, noodles and the bread in the morning.", goods: ["sauce"] },
  "Pickles & Chutneys": { tone: "leaf", text: "Sour, hot and sweet, next to rice and dosa.", goods: ["pickle"] },
  "Biscuits & Cookies": { tone: "sun", text: "Something crunchy for tea time.", goods: ["cookie"] },
  "Indian Sweets": { tone: "berry", text: "For festivals, guests and small rewards.", goods: ["laddu"] },
  "Tea & Coffee": { tone: "leaf", text: "For the first cup of the day and all the others.", goods: ["tea"] },
  "Dry Fruits & Seeds": { tone: "orange", text: "Nuts, dates and seeds for snacks and sweets.", goods: ["almond"] },
  "Ready to Eat": { tone: "berry", text: "Warm it, open it, eat it.", goods: ["meal"] },
  "Ice Cream & Desserts": { tone: "grape", text: "The sweet end of a good meal.", goods: ["cone"] },
  "Baby Care": { tone: "sky", text: "Soft things for the smallest customers.", goods: ["feeder"] },
  "Pet Care": { tone: "orange", text: "Food and care for dogs, cats, birds and fish.", goods: ["paw"] },
  "Personal Care": { tone: "sea", text: "For hair, skin and teeth, every day.", goods: ["shampoo"] },
  "Kitchen & Dining": { tone: "grape", text: "Good tools for cooking and for the table.", goods: ["pan"] },
  "Paper & Party": { tone: "sky", text: "Tissues, foil and everything for a birthday.", goods: ["tissue"] },
  "Puja & Festival": { tone: "sun", text: "Lamps, incense and colours for special days.", goods: ["diya"] },
};

const NEW_LOOK = { tone: "leaf", text: "New in our shop.", goods: ["basket"] };

export const getCategoryLook = (category) => CATEGORY_LOOKS[category] ?? NEW_LOOK;

/** @param {string[]} names all categories with products, from the server */
export const addNewCategories = (names) => [...CATEGORIES, ...names.filter((name) => !CATEGORIES.includes(name))];

/** encodeURIComponent is important here: without it, everything after "&" in "Dairy & Eggs" would be lost. */
export const categoryLink = (category) => `/search?category=${encodeURIComponent(category)}`;
