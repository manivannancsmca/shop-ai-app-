import { expect, test } from "vitest";
import { chooseChartDays, listStatusBars } from "./orderCharts.js";

const NOW = "2026-12-27";

test("the charts have the days of the list, or the last 30", () => {
  expect(chooseChartDays("2026-12-01", "2026-12-10", NOW)).toEqual({ from: "2026-12-01", to: "2026-12-10" });
  expect(chooseChartDays(undefined, undefined, NOW)).toEqual({ from: "2026-11-28", to: NOW });
});

test("one missing day is no problem", () => {
  expect(chooseChartDays("2026-12-20", undefined, NOW)).toEqual({ from: "2026-12-20", to: NOW });
  expect(chooseChartDays(undefined, "2026-11-30", NOW)).toEqual({ from: "2026-11-01", to: "2026-11-30" });
  expect(chooseChartDays("2027-01-05", undefined, NOW)).toEqual({ from: "2027-01-05", to: "2027-01-05" });
});

test("a report has at most 366 days, and the days must be in the right order", () => {
  expect(chooseChartDays("2020-01-01", NOW, NOW)).toEqual({ from: "2025-12-27", to: NOW });
  expect(chooseChartDays("2026-12-10", "2026-12-01", NOW)).toBeNull();
});

test("shows only a status that has orders, in the order of the way to the customer", () => {
  const bars = listStatusBars({ CANCELLED: 5, SHIPPED: 10, CONFIRMED: 1 });

  expect(bars.map(({ status, count, width }) => [status, count, width])).toEqual([
    ["CONFIRMED", 1, 10],
    ["SHIPPED", 10, 100],
    ["CANCELLED", 5, 50],
  ]);
  expect(bars[1]).toMatchObject({ title: "Shipped", color: "var(--chart-2)" });
  expect(listStatusBars({})).toEqual([]);
});
