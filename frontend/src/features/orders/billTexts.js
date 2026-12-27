/**
 * 1250.5 -> "₹1,250.50". On a bill, all amounts have two decimals, so they stand exactly below each other.
 * @param {number} amount
 * @param {string} currency for example "INR"
 */
export function formatAmount(amount, currency) {
  return new Intl.NumberFormat("en-IN", { style: "currency", currency, minimumFractionDigits: 2 }).format(amount);
}

/**
 * When the customer paid, or undefined for an order that nobody paid. It stays the same after a refund.
 * @param {{ progress: { status: string, changedAt: string }[] }} order
 */
export function paidAt(order) {
  return order.progress.find((step) => step.status === "CONFIRMED")?.changedAt;
}
