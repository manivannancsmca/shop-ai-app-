import { expect, test } from "vitest";
import { canBeMoved, movedText } from "./moveAll.js";

test("only products that we sell now can go to the cart", () => {
  const stock = new Map([[1, 5], [2, 0]]);
  expect(canBeMoved({ productId: 1, canBeBought: true }, stock)).toBe(true);
  expect(canBeMoved({ productId: 1, canBeBought: false }, stock)).toBe(false); // no longer sold
  expect(canBeMoved({ productId: 2, canBeBought: true }, stock)).toBe(false);
  expect(canBeMoved({ productId: 3, canBeBought: true }, stock)).toBe(false); // nothing is known about it
});

test("without an answer about the stock, try the product", () => {
  expect(canBeMoved({ productId: 1, canBeBought: true }, undefined)).toBe(true);
});

test("the text says what went to the cart and what stays", () => {
  expect(movedText(3, 0, false)).toBe("3 products are in your cart now.");
  expect(movedText(1, 1, false)).toBe("1 product is in your cart now. 1 product stays on your wishlist.");
  expect(movedText(10, 2, true)).toBe(
    "10 products are in your cart now. Your cart is full: it can have 10 different products. 2 products stay on your wishlist.",
  );
  expect(movedText(0, 2, true)).toBe(
    "Your cart is full: it can have 10 different products. 2 products stay on your wishlist.",
  );
});
