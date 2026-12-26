import { expect, test } from "vitest";
import { formatPrice, formatTimeLeft } from "./formatters.js";

test("prices use the Indian format", () => {
  expect(formatPrice(57990)).toBe("₹57,990");
  expect(formatPrice(157990)).toBe("₹1,57,990");
  expect(formatPrice(99.5)).toBe("₹99.50");
});

test("the rest of a time has minutes and seconds", () => {
  expect(formatTimeLeft(754_000)).toBe("12:34");
  expect(formatTimeLeft(9_000)).toBe("0:09");
  expect(formatTimeLeft(-5_000)).toBe("0:00");
});
