import { beforeEach, expect, test, vi } from "vitest";
import { clearRecentIds, readRecentIds, saveRecentId } from "./recentProducts.js";

let saved;

beforeEach(() => {
  saved = new Map();
  vi.stubGlobal("localStorage", {
    getItem: (key) => saved.get(key) ?? null,
    setItem: (key, value) => saved.set(key, value),
    removeItem: (key) => saved.delete(key),
  });
});

test("the newest product is first, and no product is there twice", () => {
  [1, 2, 3, 1].forEach(saveRecentId);
  expect(readRecentIds()).toEqual([1, 3, 2]);
});

test("the list keeps only the last 10 products", () => {
  [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12].forEach(saveRecentId);
  expect(readRecentIds()).toEqual([12, 11, 10, 9, 8, 7, 6, 5, 4, 3]);
});

test("the list is empty before the first product and after clearing", () => {
  expect(readRecentIds()).toEqual([]);
  saveRecentId(1);
  clearRecentIds();
  expect(readRecentIds()).toEqual([]);
});

test.each([
  ["not json", []],
  ["{}", []],
  ['[5, "../admin", null, 6]', [5, 6]],
])("a broken note %s does no harm", (text, ids) => {
  saved.set("kadai-recent-products", text);
  expect(readRecentIds()).toEqual(ids);
});

test("a full storage does not stop the page", () => {
  localStorage.setItem = () => {
    throw new Error("QuotaExceededError");
  };
  expect(() => saveRecentId(1)).not.toThrow();
});
