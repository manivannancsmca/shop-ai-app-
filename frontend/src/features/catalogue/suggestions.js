/** Each kind of suggestion has a picture and a small word at the end of its row. */
export const SUGGESTION_LOOKS = {
  PRODUCT: { icon: "search" },
  CATEGORY: { icon: "shelf", note: "Category" },
  BRAND: { icon: "star", note: "Brand" },
};

const FILTERS = { PRODUCT: "q", CATEGORY: "category", BRAND: "brand" };

/** A category or a brand opens its own page. A product name is a normal search. */
export function getSuggestionLink({ type, text }) {
  return `/search?${FILTERS[type]}=${encodeURIComponent(text)}`;
}
