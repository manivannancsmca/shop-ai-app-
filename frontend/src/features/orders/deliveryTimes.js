// The delivery times in the checkout. A day is a text like "2026-12-29", the same as in the API.

/** "2026-12-29" -> "Tue 29 Dec" */
export function formatDeliveryDay(day) {
  // "2026-12-29" is midnight in UTC, so read it in UTC too
  return new Date(day).toLocaleDateString("en-GB", { weekday: "short", day: "numeric", month: "short", timeZone: "UTC" });
}

/**
 * One group for each day, in the order of the list.
 * @param {{windowId: number, day: string, time: string, full: boolean}[]} slots
 * @returns {[string, object[]][]}
 */
export function groupByDay(slots) {
  return Object.entries(Object.groupBy(slots, (slot) => slot.day));
}

/** @param {{windowId: number, day: string} | null} chosen null: the normal delivery */
export function isChosen(slot, chosen) {
  return slot.windowId === chosen?.windowId && slot.day === chosen?.day;
}

/**
 * Why the customer cannot have the chosen time any more. null: everything is fine.
 * We never change the choice ourselves, so nobody gets another delivery without knowing it.
 */
export function findProblem(slots, chosen) {
  if (chosen === null) {
    return null;
  }
  const slot = slots.find((other) => isChosen(other, chosen));
  if (!slot) {
    return "The time you chose is not possible any more. Please choose again."; // too late, stopped, or another city
  }
  return slot.full ? "The time you chose is full now. Please choose again." : null;
}
