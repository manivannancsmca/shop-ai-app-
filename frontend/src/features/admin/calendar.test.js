import { expect, test } from "vitest";
import { addMonths, columnOf, daysOf, limitDay, sameDayIn } from "./calendar.js";

test("the months go on in the next year", () => {
  expect(addMonths("2026-12", 1)).toBe("2027-01");
  expect(addMonths("2026-01", -1)).toBe("2025-12");
});

test("a month has all its days", () => {
  expect(daysOf("2026-12")).toHaveLength(31);
  expect(daysOf("2026-02").at(-1)).toBe("2026-02-28");
  expect(daysOf("2028-02").at(-1)).toBe("2028-02-29");
});

test("the week starts on Monday", () => {
  expect(columnOf("2026-12-21")).toBe(1);
  expect(columnOf("2026-12-27")).toBe(7);
});

test("a short month uses its last day", () => {
  expect(sameDayIn("2027-02", "2027-01-31")).toBe("2027-02-28");
  expect(sameDayIn("2027-02", "2027-01-05")).toBe("2027-02-05");
});

test("a day outside the limits becomes the nearest one", () => {
  expect(limitDay("2026-12-01", "2026-12-10")).toBe("2026-12-10");
  expect(limitDay("2026-12-31", undefined, "2026-12-26")).toBe("2026-12-26");
  expect(limitDay("2026-12-15", "2026-12-10", "2026-12-26")).toBe("2026-12-15");
});
