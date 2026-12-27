import { expect, test } from "vitest";
import { getChosenFilters } from "./SearchFilters.jsx";

const texts = (address) => getChosenFilters(new URLSearchParams(address)).map(({ text }) => text);

test("each chosen filter gets a button", () => {
  expect(texts("onlyNew=true&brand=Amul&brand=Nestle&sort=NEWEST_FIRST&page=2")).toEqual(["New items", "Amul", "Nestle"]);
  expect(texts("minPrice=50&maxPrice=200")).toHaveLength(2);
  expect(texts("inStock=true&onlyNew=true")).toEqual(["In stock", "New items"]);
  expect(texts("minRating=4")).toEqual(["4+ stars"]);
  expect(texts("q=milk")).toEqual([]);
});

test("the category is a filter only next to a search text", () => {
  expect(texts("category=Bakery")).toEqual([]);
  expect(texts("q=milk&category=Bakery")).toEqual(["Bakery"]);
});

test("removing one brand keeps the others", () => {
  const [amul] = getChosenFilters(new URLSearchParams("brand=Amul&brand=Nestle"));
  expect(amul.without).toEqual({ brand: ["Nestle"] });
});
