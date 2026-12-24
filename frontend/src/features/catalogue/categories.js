/** The same names as in the categories table of product-command-service. */
export const CATEGORIES = ["Laptops", "Phones", "Audio", "Monitors", "Keyboards and mice", "Chargers and hubs"];

export const categoryLink = (category) => `/search?category=${encodeURIComponent(category)}`;
