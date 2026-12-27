import { expect, test } from "vitest";
import { addNewCategories, CATEGORIES, getCategoryLook } from "./categories.js";

test("a new category comes after the ones that we know", () => {
  expect(addNewCategories(["Bakery", "Garden"])).toEqual([...CATEGORIES, "Garden"]);
});

test("without an answer from the server, there are the categories that we know", () => {
  expect(addNewCategories([])).toEqual(CATEGORIES);
});

test("a new category has a look too", () => {
  expect(getCategoryLook("Bakery").goods).toEqual(["bread", "roll"]);
  expect(getCategoryLook("Garden").goods).toEqual(["basket"]);
});
