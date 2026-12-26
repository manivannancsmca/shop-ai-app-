export const FAILED_TITLES = { OPEN: "Needs you", RETRIED: "Sent again", IGNORED: "Ignored" };
export const FAILED_TONES = { OPEN: "error", RETRIED: "success" };

/** The server changes not more messages than this with one click. */
export const CLICK_LIMIT = 100;

/** @param {string} title for example "Sent again" @param {{done: number, left: number}} result the answer of the server */
export function describeMany(title, { done, left }) {
  const text = `${title}: ${done} ${done === 1 ? "message" : "messages"}.`;
  return left > 0 ? `${text} ${left} more are waiting, so click once more.` : text;
}

/**
 * The message key says which thing the message is about.
 * @param {{topic: string, key: string | null}} message
 * @returns {{text: string, page: string} | null} null if there is no page for it
 */
export function findSubject({ topic, key }) {
  if (!/^\d+$/.test(key ?? "")) return null;
  if (topic === "product.events.v1") return { text: `Product ${key}`, page: `/admin/products/${key}` };
  if (["order.events.v1", "inventory.events.v1", "payment.events.v1"].includes(topic)) {
    return { text: `Order KD-${key}`, page: `/admin/orders/${key}` };
  }
  return null;
}
