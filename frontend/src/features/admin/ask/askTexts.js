import { formatNumber, formatPrice } from "../../../shared/formatters.js";
import { addDays } from "../dashboard/period.js";
import { formatDays } from "../dashboard/texts.js";

/** For the buttons "Or did you mean". The names are the same as in AdminTopic.java. */
export const TOPIC_TITLES = {
  SALES: "Sales",
  BEST_SELLERS: "Best sellers",
  VISITORS: "Visitors",
  TODO: "Open work",
  ORDERS: "Orders",
  RETURNS: "Returns",
  PAYMENTS: "Payments",
  STOCK: "Stock",
  PRODUCTS: "Products",
  COUPONS: "Coupons",
  CUSTOMERS: "Customers",
  QUESTIONS: "Questions of customers",
  REVIEWS: "Reviews",
  DELIVERY: "Deliveries",
  ALERTS: "Problems",
  MESSAGES: "Failed messages",
  AI: "Use of the AI",
  DOCUMENTS: "Help documents",
};

const ORDER_HELP = {
  text: "Open the order. There you can mark it as shipped or as delivered, or cancel it. If the customer has paid, the refund starts by itself.",
  link: "/admin/orders",
  page: "Orders",
};

/** For "How do I ...?" and for "Cancel this order". Kadai changes nothing, but shows the right page. */
export const HELP = {
  SALES: { text: "In the sales report you choose the days, and you can download the numbers.", link: "/admin/reports", page: "Sales report" },
  BEST_SELLERS: { text: "The sales report shows the best sellers of the days that you choose.", link: "/admin/reports", page: "Sales report" },
  VISITORS: { text: "The sales report shows how many visitors came, and where they came from.", link: "/admin/reports", page: "Sales report" },
  TODO: { text: "The dashboard shows all the work that waits. Click a line to open the list.", link: "/admin", page: "Dashboard" },
  ORDER: ORDER_HELP,
  ORDERS: ORDER_HELP,
  RETURNS: { text: 'Click "Accept" or "Refuse" next to a return. When the product is back, click "Arrived, refund". Then the customer gets the money.', link: "/admin/returns", page: "Returns" },
  PAYMENTS: { text: "To send money back, cancel the order or receive the return. The refund then starts by itself.", link: "/admin/payments", page: "Payments" },
  STOCK: { text: 'Click "Change" next to a product, and write how many pieces came or went.', link: "/admin/stock", page: "Stock" },
  PRODUCTS: { text: 'Click a product to change its details, its price or its photo, to publish it, or to stop selling it. "Add product" creates a new one.', link: "/admin/products", page: "Products" },
  COUPONS: { text: '"New coupon" creates a code. With "Stop", customers cannot use a coupon any more.', link: "/admin/coupons", page: "Coupons" },
  CUSTOMERS: { text: "Open a customer. There you see the orders, and you can block or unblock the account.", link: "/admin/customers", page: "Customers" },
  QUESTIONS: { text: 'Click a question, write your answer and click "Send answer". The customer gets it by email.', link: "/admin/support?status=OPEN", page: "Questions" },
  REVIEWS: { text: "Click a review to hide it or to show it again. Hide only reviews with bad words or personal data.", link: "/admin/reviews", page: "Reviews" },
  DELIVERY: { text: '"New delivery time" adds a time. You can also change how many orders you bring each day, stop a time, and add days without delivery.', link: "/admin/delivery", page: "Delivery times" },
  ALERTS: { text: "Click an alert to read what happened, and to open the page that helps. When the problem is gone, the shop marks it as solved by itself.", link: "/admin/alerts", page: "Alerts" },
  MESSAGES: { text: "Click a message to read the problem. There you can send it again or ignore it.", link: "/admin/failed-messages?status=OPEN", page: "Failed messages" },
  AI: { text: "On the page of the AI assistant you switch it on or off for customers, and you set the limits for one day.", link: "/admin/ai", page: "AI assistant" },
  DOCUMENTS: { text: 'Open a document to change it, to publish it or to hide it from customers. "Add document" creates a new one.', link: "/admin/documents", page: "Help documents" },
};

/**
 * countText(3, ["order", "orders"], "to pack", "Ravi") -> 'There are 3 orders to pack for "Ravi".'
 * @param {number} total
 * @param {[string, string]} names for one, and for all other numbers
 * @param {string} [what] more about them
 * @param {string} [word] the text that we searched
 */
export function countText(total, [one, many], what = "", word = "") {
  const start = total === 1 ? `There is 1 ${one}` : `There are ${total === 0 ? "no" : formatNumber(total)} ${many}`;
  return `${[start, what, word && `for "${word}"`].filter(Boolean).join(" ")}.`;
}

/**
 * The days for the filter of a list. The lists know when an order came in, but not when it was cancelled.
 * So with a status, "cancelled yesterday" shows all days, and the answer says so.
 */
export function chooseDays(from, to, status) {
  return from && !status ? { from, to } : {};
}

/**
 * priceText(null, 149.99) -> "below ₹150". The AI service sends 149.99, because both limits are included.
 * Returns an empty text without a limit.
 */
export function priceText(min, max) {
  const above = min != null && isLastCoin(min, 1);
  const below = max != null && isLastCoin(max, 99);
  if (min != null && min === max) return `for exactly ${formatPrice(min)}`;
  const from = min != null && (above ? `above ${formatPrice(roundCoins(min - 0.01))}` : `from ${formatPrice(min)}`);
  const to = max != null && (below ? `below ${formatPrice(roundCoins(max + 0.01))}` : `up to ${formatPrice(max)}`);
  return [from, to].filter(Boolean).join(above && below ? " and " : " ");
}

function isLastCoin(price, coins) {
  return Math.round(price * 100) % 100 === coins;
}

function roundCoins(price) {
  return Math.round(price * 100) / 100;
}

/** The days of the question. Without days, we take the last 30. */
export function readDays({ from, to }, now) {
  return from ? { from, to } : { from: addDays(now, -29), to: now };
}

/** "today", "yesterday" and "in the last 30 days" are easier to read than dates. */
export function daysText({ from, to }, now) {
  if (from === now && to === now) return "today";
  if (from === to && to === addDays(now, -1)) return "yesterday";
  if (to === now && from === addDays(now, -29)) return "in the last 30 days";
  return from === to ? `on ${formatDays(from, to)}` : `from ${formatDays(from, to)}`;
}

/** "ravi customer" -> "ravi". But only "customer" stays. */
export function withoutCustomer(word) {
  return word.replace(/ customer\b/i, "");
}
