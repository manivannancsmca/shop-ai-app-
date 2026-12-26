/**
 * 57990 -> "₹57,990"
 * @param {number} amount
 */
export function formatPrice(amount, currency = "INR") {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency,
    minimumFractionDigits: Number.isInteger(amount) ? 0 : 2,
    maximumFractionDigits: 2,
  }).format(amount);
}

/**
 * 123456 -> "1,23,456"
 * @param {number} number
 */
export function formatNumber(number) {
  return number.toLocaleString("en-IN");
}

/**
 * "2026-12-23T10:15:00Z" -> "23 December 2026"
 * @param {string} date
 */
export function formatDate(date) {
  return new Date(date).toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric" });
}

/** Like formatDate, but with the time. */
export function formatDateTime(date) {
  return new Date(date).toLocaleString("en-GB", { day: "numeric", month: "long", hour: "2-digit", minute: "2-digit" });
}

/**
 * 754000 -> "12:34" (minutes and seconds)
 * @param {number} milliseconds
 */
export function formatTimeLeft(milliseconds) {
  const seconds = Math.max(0, Math.ceil(milliseconds / 1000));
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
}
