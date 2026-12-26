import { expect, test } from "vitest";
import { findRingParts, findTicks, groupDays, groupStatuses, growth, listSources, share, toCsv } from "./reportMath.js";

test("compares with the time before", () => {
  expect(growth(150, 100)).toBe(50);
  expect(growth(80, 100)).toBe(-20);
  expect(growth(0, 0)).toBeNull();
  expect(growth(5, 0)).toBeNull();
});

test("a share of nothing is 0", () => {
  expect(share(1, 4)).toBe(25);
  expect(share(0, 0)).toBe(0);
});

// Thursday to Friday of the next week, over the end of the year
const days = Array.from({ length: 9 }, (_, i) => ({
  day: new Date(Date.UTC(2026, 11, 31 + i)).toISOString().slice(0, 10),
  revenue: 100.5,
  orders: 1,
  purchases: 1,
}));

test("a week starts on Monday", () => {
  expect(groupDays(days, "WEEK")).toEqual([
    { from: "2026-12-31", to: "2027-01-03", revenue: 402, orders: 4, purchases: 4 },
    { from: "2027-01-04", to: "2027-01-08", revenue: 502.5, orders: 5, purchases: 5 },
  ]);
});

test("groups by month, or not at all", () => {
  expect(groupDays(days, "MONTH").map((group) => group.orders)).toEqual([1, 8]);
  expect(groupDays(days, "DAY")).toHaveLength(9);
});

test("the lines of the chart have round numbers", () => {
  expect(findTicks(6240)).toEqual([0, 2000, 4000, 6000, 8000]);
  expect(findTicks(8000)).toEqual([0, 2000, 4000, 6000, 8000]);
  expect(findTicks(0)).toEqual([0, 1, 2, 3, 4]);
});

test("every order status is in one group", () => {
  const groups = groupStatuses({ PLACED: 1, STOCK_RESERVED: 2, CONFIRMED: 3, DELIVERED: 4, REFUNDED: 5, CANCELLED: 1 });
  expect(groups.map((group) => group.count)).toEqual([4, 0, 3, 3, 6]);
});

test("the parts of the ring follow each other", () => {
  const parts = findRingParts([
    { title: "Delivered", color: "green", count: 3 },
    { title: "Shipped", color: "blue", count: 0 },
    { title: "Cancelled", color: "red", count: 1 },
  ]);
  expect(parts.map(({ title, start, size }) => [title, start, size])).toEqual([["Delivered", 0, 0.75], ["Cancelled", 0.75, 0.25]]);
  expect(parts[0].path).toMatch(/^M 60.00 11.00 A 49 49 0 1 1 /); // starts at the top, and is longer than a half
  expect(parts[1].path).toMatch(/^M 11.00 60.00 A 49 49 0 0 1 /);
});

test("one part is the full ring, and no orders are no parts", () => {
  expect(findRingParts([{ title: "Delivered", color: "green", count: 5 }])[0].path).toMatch(/ Z$/);
  expect(findRingParts([{ title: "Delivered", color: "green", count: 0 }])).toEqual([]);
});

test("the biggest source is first", () => {
  expect(listSources({ DIRECT: 1, SEARCH: 3 }).slice(0, 2)).toEqual([
    { title: "Search engines", count: 3, percent: 75 },
    { title: "Direct", count: 1, percent: 25 },
  ]);
});

test("writes a file for Excel", () => {
  expect(toCsv([{ from: "2026-12-01", to: "2026-12-07", orders: 3, purchases: 2, revenue: 402 }])).toBe(
    "First day,Last day,Orders,Paid orders,Revenue in rupees\r\n2026-12-01,2026-12-07,3,2,402.00",
  );
});
