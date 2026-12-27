/** What the customer reads for each order status. */
export const STATUS_TITLES = {
  PLACED: "Order placed",
  STOCK_RESERVED: "Stock reserved",
  CONFIRMED: "Paid and confirmed",
  PACKED: "Packed",
  SHIPPED: "Shipped",
  DELIVERED: "Delivered",
  CANCELLED: "Cancelled",
  REFUND_PENDING: "Refund started",
  REFUNDED: "Refunded",
};

/** The same for a product that the customer sends back. */
export const RETURN_TITLES = {
  REQUESTED: "Return requested",
  ACCEPTED: "Return accepted",
  REFUND_PENDING: "Refund started",
  REFUNDED: "Refunded",
  REFUSED: "Return refused",
};

const NORMAL_WAY = ["PLACED", "STOCK_RESERVED", "CONFIRMED", "PACKED", "SHIPPED", "DELIVERED"];

/**
 * The steps that still come. A cancelled order has none.
 * @param {string} status
 */
export function nextSteps(status) {
  const position = NORMAL_WAY.indexOf(status);
  return position === -1 ? [] : NORMAL_WAY.slice(position + 1);
}

/** We still have to bring this order, so its delivery time is important. */
export function isOnItsWay(status) {
  return canBeCancelled(status) || status === "SHIPPED";
}

/** The customer paid, and our team must pack the order and send it. */
export function isToSend(status) {
  return ["CONFIRMED", "PACKED"].includes(status);
}

/** The same rule as in Order.java: until the order is shipped. */
export function canBeCancelled(status) {
  return ["PLACED", "STOCK_RESERVED", "CONFIRMED", "PACKED"].includes(status);
}
