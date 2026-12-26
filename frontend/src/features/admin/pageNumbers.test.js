import { expect, test } from "vitest";
import { pageNumbers, readPage } from "./pageNumbers.js";

test("a few pages have no gap", () => {
  expect(pageNumbers(0, 1)).toEqual([0]);
  expect(pageNumbers(1, 2)).toEqual([0, 1]);
  expect(pageNumbers(3, 7)).toEqual([0, 1, 2, 3, 4, 5, 6]);
});

test("many pages show the first, the last and the ones around the open page", () => {
  expect(pageNumbers(0, 20)).toEqual([0, 1, 2, 3, 4, null, 19]);
  expect(pageNumbers(5, 20)).toEqual([0, null, 4, 5, 6, null, 19]);
  expect(pageNumbers(19, 20)).toEqual([0, null, 15, 16, 17, 18, 19]);
});

test("every page is there once, and a gap is never only one page", () => {
  for (let pages = 1; pages <= 12; pages++) {
    for (let page = 0; page < pages; page++) {
      const numbers = pageNumbers(page, pages);
      expect(numbers).toContain(page);
      numbers.forEach((number, i) => {
        if (i === 0) return;
        if (number === null) expect(numbers[i + 1] - numbers[i - 1]).toBeGreaterThan(2);
        else if (numbers[i - 1] !== null) expect(number).toBe(numbers[i - 1] + 1);
      });
    }
  }
});

test("reads the page that the admin wrote", () => {
  expect(readPage("3", 62)).toBe(2);
  expect(readPage(" 62 ", 62)).toBe(61);
  expect(readPage("99", 62)).toBe(61);
  expect(readPage("0", 62)).toBe(0);
  expect(readPage("", 62)).toBeNull();
  expect(readPage("-1", 62)).toBeNull();
  expect(readPage("two", 62)).toBeNull();
});
