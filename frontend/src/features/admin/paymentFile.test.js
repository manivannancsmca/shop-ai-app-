import { expect, test } from "vitest";
import { formatMonth, listMonths, toPaymentCsv } from "./paymentFile.js";

test("lists the months, also over the end of a year", () => {
  expect(listMonths("2026-01-31", 3)).toEqual(["2026-01", "2025-12", "2025-11"]);
  expect(formatMonth("2026-12")).toBe("December 2026");
});

const payment = {
  orderId: 10001,
  startedAt: "2026-12-05T10:00:00Z",
  amount: 1250.5,
  refunded: 0,
  currency: "INR",
  status: "SUCCEEDED",
  reference: "abc-1",
  refunds: [],
};

test("writes one line for each paid order", () => {
  const returned = {
    ...payment,
    refunded: 100,
    refunds: [{ status: "DONE", amount: 100 }, { status: "PENDING", amount: 50 }],
  };
  expect(toPaymentCsv([payment, returned]).split("\r\n")).toEqual([
    "Order,Day,Paid,Refunded,Refund started,Currency,Status,Payment reference",
    "KD-10001,2026-12-05,1250.50,0.00,0.00,INR,Paid,abc-1",
    "KD-10001,2026-12-05,1250.50,100.00,50.00,INR,Paid,abc-1",
  ]);
});

test("the refund of a cancelled order is the whole amount", () => {
  expect(toPaymentCsv([{ ...payment, status: "REFUND_PENDING" }])).toContain(",1250.50,0.00,1250.50,INR,Refund started,");
});

test("uses the day in India", () => {
  // 1 January, 00:30 in India
  expect(toPaymentCsv([{ ...payment, startedAt: "2026-12-31T19:00:00Z" }])).toContain("KD-10001,2027-01-01,");
});
