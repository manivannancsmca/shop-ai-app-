import { expect, test } from "vitest";
import { formatAmount, paidAt } from "./billTexts.js";

test.each([
  [100, "₹100.00"],
  [1250.5, "₹1,250.50"],
  [0.1 + 0.2, "₹0.30"], // the computer says 0.30000000000000004
  [123456, "₹1,23,456.00"],
])("the amount %s is %s on the bill", (amount, text) => {
  expect(formatAmount(amount, "INR")).toBe(text);
});

test("an order is paid when the payment was received, also after a refund", () => {
  const progress = [
    { status: "STOCK_RESERVED", changedAt: "2026-12-01T10:00:00Z" },
    { status: "CONFIRMED", changedAt: "2026-12-01T10:05:00Z" },
    { status: "REFUNDED", changedAt: "2026-12-02T09:00:00Z" },
  ];
  expect(paidAt({ progress })).toBe("2026-12-01T10:05:00Z");
});

test("a cancelled order without a payment has no bill", () => {
  expect(paidAt({ progress: [{ status: "PLACED" }, { status: "CANCELLED" }] })).toBeUndefined();
});
