import { expect, test } from "vitest";
import { nextOrder } from "./columnOrder.js";

const TOTAL = { title: "Total", sort: "total", kind: "number" };
const NAME = { title: "Customer", sort: "fullName", kind: "text" };

test("a number starts with the highest one, and a name with A", () => {
  expect(nextOrder(TOTAL, {})).toEqual({ sort: "total", desc: true });
  expect(nextOrder(NAME, {})).toEqual({ sort: "fullName", desc: false });
});

test("the second click turns the order around, the third one removes it", () => {
  expect(nextOrder(TOTAL, { sort: "total", desc: true })).toEqual({ sort: "total", desc: false });
  expect(nextOrder(TOTAL, { sort: "total" })).toEqual({ sort: "", desc: false });
  expect(nextOrder(NAME, { sort: "fullName" })).toEqual({ sort: "fullName", desc: true });
  expect(nextOrder(NAME, { sort: "fullName", desc: true })).toEqual({ sort: "", desc: false });
});

test("a status starts with its first group", () => {
  expect(nextOrder({ title: "Status", sort: "status", kind: "group" }, {})).toEqual({ sort: "status", desc: false });
});

test("another column starts again", () => {
  expect(nextOrder(NAME, { sort: "total", desc: true })).toEqual({ sort: "fullName", desc: false });
});
