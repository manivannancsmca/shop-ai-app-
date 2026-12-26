import { expect, test } from "vitest";
import { findChoice, listDays } from "./listDays.js";

const NOW = "2026-12-24";

test("the first choice is every day", () => {
  expect(listDays(NOW)[0]).toEqual(["", "Any day", "", ""]);
  expect(findChoice(listDays(NOW), "", "")).toBe("");
});

test("finds the choice of the days in the address", () => {
  expect(findChoice(listDays(NOW), NOW, NOW)).toBe("TODAY");
  expect(findChoice(listDays(NOW), "2026-12-18", NOW)).toBe("LAST_7");
  expect(findChoice(listDays(NOW), "2026-11-01", "2026-11-30")).toBe("LAST_MONTH");
});

test("all other days are the own days of the admin", () => {
  expect(findChoice(listDays(NOW), "2026-12-01", "2026-12-03")).toBe("OWN");
  expect(findChoice(listDays(NOW), "2026-12-01", "")).toBe("OWN");
});

test("coupons end in the future", () => {
  expect(listDays(NOW, true).map(([name]) => name)).toEqual(["", "TODAY", "NEXT_7", "NEXT_30"]);
  expect(findChoice(listDays(NOW, true), NOW, "2026-12-30")).toBe("NEXT_7");
});
