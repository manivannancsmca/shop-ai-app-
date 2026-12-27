/** Who sent the event. */
export const SERVICE_TITLES = {
  "order-service": "Orders",
  "inventory-service": "Stock",
  "payment-service": "Payment",
};

/** What each event means, in simple words. */
export const EVENT_TITLES = {
  OrderPlaced: "The customer placed the order",
  StockReserved: "The items are set aside",
  StockRejected: "There are not enough items",
  PaymentCompleted: "The customer paid",
  PaymentFailed: "The payment did not work",
  OrderConfirmed: "The order is confirmed",
  OrderPacked: "The order is packed",
  OrderShipped: "The parcel was sent",
  OrderDelivered: "The parcel arrived",
  OrderCancelled: "The order was cancelled",
  StockReleased: "The items are back in the stock",
  PaidTooLate: "The customer paid too late",
  RefundCompleted: "The money was sent back",
  ReturnRequested: "The customer wants to return a product",
  ReturnAccepted: "The return was accepted",
  ReturnRefused: "The return was refused",
  ReturnSent: "The customer sent the product back",
  ReturnReceived: "The returned product arrived",
  ReturnCancelled: "The customer cancelled the return",
};

const NOTES_FOR_ADMIN = {
  "You cancelled the order.": "The customer cancelled the order.",
  "The shop cancelled your order.": "The shop cancelled the order.",
};

/** order-service writes the notes for the customer. An admin needs some of them in other words. */
export function noteForAdmin(note) {
  return NOTES_FOR_ADMIN[note] ?? note;
}

/** What the order waits for, and which program must do it. */
export const WAITING_TEXTS = {
  STOCK: "Waiting for inventory-service to set the items aside.",
  PAYMENT: "Waiting for the customer to pay.",
  REFUND: "Waiting for payment-service to send the money back.",
  STOCK_BACK: "Waiting for inventory-service to put the items back into the stock.",
};

const NORMAL_DELAY = 10; // seconds

/**
 * Normally an event needs about one second. If it needed much longer, order-service or Kafka was down.
 * @param {{occurredAt: string, savedAt: string}} event
 * @returns {string | null} for example "arrived 3 minutes later"
 */
export function writeDelay({ occurredAt, savedAt }) {
  const seconds = Math.round((new Date(savedAt) - new Date(occurredAt)) / 1000);
  if (seconds <= NORMAL_DELAY) return null;
  if (seconds < 120) return `arrived ${seconds} seconds later`;
  if (seconds < 7200) return `arrived ${Math.round(seconds / 60)} minutes later`;
  return `arrived ${Math.round(seconds / 3600)} hours later`;
}
