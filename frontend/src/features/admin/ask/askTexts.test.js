import { expect, test } from "vitest";
import { chooseDays, countText, daysText, priceText, readDays, withoutCustomer } from "./askTexts.js";

const ORDERS = ["order", "orders"];
const NOW = "2026-12-27";

test("says how many there are", () => {
  expect(countText(0, ORDERS)).toBe("There are no orders.");
  expect(countText(1, ORDERS, "to pack")).toBe("There is 1 order to pack.");
  expect(countText(1234, ORDERS, "to pack", "Ravi")).toBe('There are 1,234 orders to pack for "Ravi".');
});

test("a list has the days of the question only without a status", () => {
  expect(chooseDays("2026-12-26", "2026-12-26", null)).toEqual({ from: "2026-12-26", to: "2026-12-26" });
  expect(chooseDays("2026-12-26", "2026-12-26", "CANCELLED")).toEqual({});
  expect(chooseDays(null, null, null)).toEqual({});
});

test("without days in the question, it takes the last 30", () => {
  expect(readDays({ from: null, to: null }, NOW)).toEqual({ from: "2026-11-28", to: NOW });
  expect(readDays({ from: "2026-11-01", to: "2026-11-30" }, NOW)).toEqual({ from: "2026-11-01", to: "2026-11-30" });
});

test("writes the price like a person", () => {
  expect(priceText(null, 149.99)).toBe("below ₹150");
  expect(priceText(null, 150)).toBe("up to ₹150");
  expect(priceText(500.01, null)).toBe("above ₹500");
  expect(priceText(500, null)).toBe("from ₹500");
  expect(priceText(100, 200)).toBe("from ₹100 up to ₹200");
  expect(priceText(100.01, 199.99)).toBe("above ₹100 and below ₹200");
  expect(priceText(150, 150)).toBe("for exactly ₹150");
  expect(priceText(null, null)).toBe("");
  expect(priceText(undefined, undefined)).toBe(""); // from the address of a page without a price
});

test("writes the days like a person", () => {
  expect(daysText({ from: NOW, to: NOW }, NOW)).toBe("today");
  expect(daysText({ from: "2026-12-26", to: "2026-12-26" }, NOW)).toBe("yesterday");
  expect(daysText({ from: "2026-11-28", to: NOW }, NOW)).toBe("in the last 30 days");
  expect(daysText({ from: "2026-12-24", to: "2026-12-24" }, NOW)).toBe("on 24 Dec 2026");
  expect(daysText({ from: "2026-11-01", to: "2026-11-30" }, NOW)).toBe("from 1 Nov to 30 Nov 2026");
});

test("takes \"customer\" out of a name", () => {
  expect(withoutCustomer("ravi customer")).toBe("ravi");
  expect(withoutCustomer("Test Customer rice")).toBe("Test rice");
  expect(withoutCustomer("ravi")).toBe("ravi");
});
