import { PAYMENT_TITLES } from "./paymentTexts.js";

/**
 * This month and the months before it, the newest first.
 * listMonths("2026-01-15", 3) -> ["2026-01", "2025-12", "2025-11"]
 * @param {string} today
 * @param {number} count
 */
export function listMonths(today, count) {
  const [year, month] = today.split("-").map(Number);
  return Array.from({ length: count }, (_, i) => new Date(Date.UTC(year, month - 1 - i, 1)).toISOString().slice(0, 7));
}

/** formatMonth("2026-12") -> "December 2026" */
export function formatMonth(month) {
  return new Date(`${month}-01`).toLocaleDateString("en-GB", { month: "long", year: "numeric", timeZone: "UTC" });
}

/** A text for Excel, one line for each paid order. No value has a comma, so nothing needs quotes. */
export function toPaymentCsv(payments) {
  const lines = payments.map((payment) =>
    [
      `KD-${payment.orderId}`,
      // The day in India. Sweden writes a date like "2026-12-24"
      new Date(payment.startedAt).toLocaleDateString("sv-SE", { timeZone: "Asia/Kolkata" }),
      payment.amount.toFixed(2),
      payment.refunded.toFixed(2),
      sumOpenRefunds(payment).toFixed(2),
      payment.currency,
      PAYMENT_TITLES[payment.status],
      payment.reference,
    ].join(","),
  );
  return ["Order,Day,Paid,Refunded,Refund started,Currency,Status,Payment reference", ...lines].join("\r\n");
}

/** The money that is still on its way back to the customer. */
function sumOpenRefunds(payment) {
  const ofReturns = payment.refunds
    .filter((refund) => refund.status === "PENDING")
    .reduce((sum, refund) => sum + refund.amount, 0);
  // A cancelled order: the whole amount
  return payment.status === "REFUND_PENDING" ? payment.amount : ofReturns;
}
