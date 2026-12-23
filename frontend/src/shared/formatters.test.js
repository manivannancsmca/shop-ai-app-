import { expect, test } from "vitest";
import { formatPrice } from "./formatters.js";

test("prices use the Indian format", () => {
  expect(formatPrice(57990)).toBe("₹57,990");
  expect(formatPrice(157990)).toBe("₹1,57,990");
  expect(formatPrice(99.5)).toBe("₹99.50");
});
