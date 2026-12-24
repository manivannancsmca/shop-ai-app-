import { expect, test } from "vitest";
import { CATEGORIES } from "../features/catalogue/categories.js";
import { findDrawing, findDrawingKey } from "./productDrawings.jsx";

test("finds the drawing by a word in the name, also in the plural", () => {
  expect(findDrawingKey("Fresh Bananas")).toBe("banana");
  expect(findDrawingKey("Tomatoes")).toBe("tomato");
});

test("the last word says what the product is", () => {
  expect(findDrawingKey("Orange Juice")).toBe("juice");
  expect(findDrawingKey("Bread Rolls")).toBe("roll");
});

test("chocolate is not cola", () => {
  expect(findDrawingKey("Dark Chocolate")).toBe("chocolate");
});

test("every category has its own drawing, and an unknown product gets the basket", () => {
  const basket = findDrawing("Something new", "Something else");
  expect(basket).toBeDefined();
  for (const category of CATEGORIES) {
    expect(findDrawing("Something new", category)).not.toBe(basket);
  }
});
