import { expect, test } from "vitest";
import { isRefundOpen } from "./paymentTexts.js";

test("a refund is open for a cancelled order and for a return", () => {
  expect(isRefundOpen({ status: "SUCCEEDED", refunds: [] })).toBe(false);
  expect(isRefundOpen({ status: "REFUND_PENDING", refunds: [] })).toBe(true);
  expect(isRefundOpen({ status: "SUCCEEDED", refunds: [{ status: "DONE" }, { status: "PENDING" }] })).toBe(true);
  expect(isRefundOpen({ status: "SUCCEEDED", refunds: [{ status: "DONE" }] })).toBe(false);
});
