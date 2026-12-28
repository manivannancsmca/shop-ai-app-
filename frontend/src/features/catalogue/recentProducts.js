const RECENT_NOTE = "kadai-recent-products";
const MAX_PRODUCTS = 10; // one row on the start page

/**
 * The ids of the last products that the customer opened here, the newest first.
 * We save only the ids. The name and the price can change, so the page always loads them again.
 * @returns {number[]}
 */
export function readRecentIds() {
  try {
    const ids = JSON.parse(localStorage.getItem(RECENT_NOTE));
    return Array.isArray(ids) ? ids.filter(Number.isInteger).slice(0, MAX_PRODUCTS) : [];
  } catch {
    return []; // somebody changed the note
  }
}

export function saveRecentId(id) {
  const otherIds = readRecentIds().filter((otherId) => otherId !== id);
  try {
    localStorage.setItem(RECENT_NOTE, JSON.stringify([id, ...otherIds].slice(0, MAX_PRODUCTS)));
  } catch {
    // The storage of the browser is full. The product page must work without this list.
  }
}

export function clearRecentIds() {
  localStorage.removeItem(RECENT_NOTE);
}
