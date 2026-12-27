import { expect, test } from "vitest";
import { writeIds } from "./catalogueHooks.js";

test("every product is only once in the address", () => {
  expect(writeIds([7, 9, 7])).toBe("7,9");
});

test("the orders in the chat have no product ids", () => {
  expect(writeIds([undefined, undefined])).toBe("");
  expect(writeIds([undefined, 7])).toBe("7");
});
