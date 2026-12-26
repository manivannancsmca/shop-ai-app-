import { expect, test } from "vitest";
import { findProblem, formatDeliveryDay, groupByDay } from "./deliveryTimes.js";

const slots = [
  { windowId: 1, day: "2026-12-29", time: "10 am to 1 pm", full: false },
  { windowId: 2, day: "2026-12-29", time: "4 pm to 7 pm", full: true },
  { windowId: 1, day: "2026-12-30", time: "10 am to 1 pm", full: false },
];

test("a day is short and has its weekday", () => {
  expect(formatDeliveryDay("2026-12-29")).toBe("Tue 29 Dec");
});

test("the times of one day are together", () => {
  expect(groupByDay(slots)).toEqual([
    ["2026-12-29", [slots[0], slots[1]]],
    ["2026-12-30", [slots[2]]],
  ]);
  expect(groupByDay([])).toEqual([]);
});

test("a chosen time can be gone", () => {
  expect(findProblem(slots, { windowId: 1, day: "2026-12-29" })).toBe(null);
  expect(findProblem(slots, { windowId: 2, day: "2026-12-29" })).toMatch("is full now");
  expect(findProblem(slots, { windowId: 2, day: "2026-12-30" })).toMatch("is not possible any more"); // the shop stopped it
  expect(findProblem([], { windowId: 1, day: "2026-12-29" })).toMatch("is not possible any more"); // another city
  expect(findProblem(slots, null)).toBe(null); // the normal delivery is always possible
});
