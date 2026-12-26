/** "2026-12-24" -> "24 Dec 2026", or "24 Dec" without the year */
export function formatDay(day, withYear = true) {
  return new Date(day).toLocaleDateString("en-GB", {
    day: "numeric",
    month: "short",
    year: withYear ? "numeric" : undefined,
    timeZone: "UTC", // "2026-12-24" is midnight in UTC, so read it in UTC too
  });
}

/** "2026-12-01" -> "Dec" */
export function formatMonth(day) {
  return new Date(day).toLocaleDateString("en-GB", { month: "short", timeZone: "UTC" });
}

/** "24 Dec 2026", or "1 Dec to 24 Dec 2026" */
export function formatDays(from, to) {
  if (from === to) {
    return formatDay(from);
  }
  const isSameYear = from.slice(0, 4) === to.slice(0, 4);
  return `${formatDay(from, !isSameYear)} to ${formatDay(to)}`;
}

/** 120000 -> "₹1.2L", for the small space next to a chart */
export function formatShortPrice(amount) {
  return new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", notation: "compact" }).format(amount);
}
