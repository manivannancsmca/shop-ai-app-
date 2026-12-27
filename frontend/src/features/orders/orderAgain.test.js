import { expect, test } from "vitest";
import { planCart } from "./orderAgain.js";

const MILK = { productId: 1, name: "Milk", quantity: 3 };
const BREAD = { productId: 2, name: "Bread", quantity: 1 };

test("all products go into an empty cart", () => {
  const stock = new Map([[1, 10], [2, 10]]);
  expect(planCart([MILK, BREAD], [], stock)).toEqual({ toSave: [MILK, BREAD], notes: [] });
});

test("a product without stock is left out", () => {
  const stock = new Map([[1, 0]]); // nothing is known about the bread
  expect(planCart([MILK, BREAD], [], stock)).toEqual({
    toSave: [],
    notes: ["Milk is not available now.", "Bread is not available now."],
  });
});

test("with too little stock, the customer gets what is there", () => {
  expect(planCart([MILK], [], new Map([[1, 2]]))).toEqual({
    toSave: [{ ...MILK, quantity: 2 }],
    notes: ["Milk: we have only 2, and not 3."],
  });
});

test("the larger quantity stays in the cart", () => {
  const stock = new Map([[1, 10], [2, 10]]);
  const cart = [{ productId: 1, quantity: 2 }, { productId: 2, quantity: 5 }];
  expect(planCart([MILK, BREAD], cart, stock).toSave).toEqual([MILK]);
});

test("without an answer about the stock, try all products", () => {
  expect(planCart([MILK, BREAD], [], null)).toEqual({ toSave: [MILK, BREAD], notes: [] });
});
