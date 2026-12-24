// The days of a report. A day is a text like "2026-12-24", the same as in the API.

export const PERIOD_TITLES = {
  LAST_7: "Last 7 days",
  LAST_30: "Last 30 days",
  LAST_90: "Last 90 days",
  THIS_MONTH: "This month",
  LAST_MONTH: "Last month",
  OWN: "Choose the days",
};

/** The day in India. Sweden writes a date like "2026-12-24". */
export function today() {
  return new Date().toLocaleDateString("sv-SE", { timeZone: "Asia/Kolkata" });
}

/** addDays("2026-12-31", 1) -> "2027-01-01" */
export function addDays(day, count) {
  const date = new Date(day);
  date.setUTCDate(date.getUTCDate() + count);
  return date.toISOString().slice(0, 10);
}

/**
 * Reads the period from the address, for example ?period=LAST_7 or ?period=OWN&from=2026-12-01&to=2026-12-10
 * @param {URLSearchParams} params
 * @param {string} now the day of today
 * @returns {{name: string, from: string, to: string}}
 */
export function readPeriod(params, now) {
  const name = params.get("period");
  const firstOfMonth = `${now.slice(0, 7)}-01`;

  if (name === "LAST_7") return { name, from: addDays(now, -6), to: now };
  if (name === "LAST_90") return { name, from: addDays(now, -89), to: now };
  if (name === "THIS_MONTH") return { name, from: firstOfMonth, to: now };
  if (name === "LAST_MONTH") {
    const lastDay = addDays(firstOfMonth, -1);
    return { name, from: `${lastDay.slice(0, 7)}-01`, to: lastDay };
  }
  if (name === "OWN" && params.get("from") && params.get("to")) {
    return { name, from: params.get("from"), to: params.get("to") };
  }
  return { name: "LAST_30", from: addDays(now, -29), to: now };
}
