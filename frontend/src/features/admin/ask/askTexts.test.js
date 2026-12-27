import { expect, test } from "vitest";
import { chooseDays, countText, daysText, readDays } from "./askTexts.js";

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

test("writes the days like a person", () => {
  expect(daysText({ from: NOW, to: NOW }, NOW)).toBe("today");
  expect(daysText({ from: "2026-12-26", to: "2026-12-26" }, NOW)).toBe("yesterday");
  expect(daysText({ from: "2026-11-28", to: NOW }, NOW)).toBe("in the last 30 days");
  expect(daysText({ from: "2026-12-24", to: "2026-12-24" }, NOW)).toBe("on 24 Dec 2026");
  expect(daysText({ from: "2026-11-01", to: "2026-11-30" }, NOW)).toBe("from 1 Nov to 30 Nov 2026");
});
