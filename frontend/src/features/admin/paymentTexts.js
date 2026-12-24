/** What the admin reads for each payment status. */
export const PAYMENT_TITLES = {
  NEW: "Not paid yet",
  STARTED: "On the payment page",
  UNKNOWN: "No answer from the payment company",
  SUCCEEDED: "Paid",
  FAILED: "Failed",
  CANCELLED: "Cancelled, not paid",
  REFUND_PENDING: "Refund started",
  REFUNDED: "Refunded",
};

/** The colour of the badge. A status without a tone is grey. */
export const PAYMENT_TONES = {
  UNKNOWN: "warning",
  SUCCEEDED: "success",
  FAILED: "error",
  CANCELLED: "error",
  REFUND_PENDING: "warning",
};

/** True if money is on its way back to the customer: for a cancelled order, or for a returned product. */
export function isRefundOpen(payment) {
  return payment.status === "REFUND_PENDING" || payment.refunds.some((refund) => refund.status === "PENDING");
}
