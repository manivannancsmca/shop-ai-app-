import { addDays, readPeriod } from "./dashboard/period.js";

export const OWN_DAYS = "OWN";

/**
 * The choices of the date filter: [name, title, first day, last day]. Without days, it is every day.
 * @param {string} now the day of today, for example "2026-12-24"
 * @param {boolean} [isComing] true: the days of the list are in the future, for example the last day of a coupon
 */
export function listDays(now, isComing = false) {
  const period = (name, title) => {
    const { from, to } = readPeriod(new URLSearchParams({ period: name }), now);
    return [name, title, from, to];
  };
  const days = isComing
    ? [["NEXT_7", "Next 7 days", now, addDays(now, 6)], ["NEXT_30", "Next 30 days", now, addDays(now, 29)]]
    : [
        ["YESTERDAY", "Yesterday", addDays(now, -1), addDays(now, -1)],
        period("LAST_7", "Last 7 days"),
        period("LAST_30", "Last 30 days"),
        period("THIS_MONTH", "This month"),
        period("LAST_MONTH", "Last month"),
      ];
  return [["", "Any day", "", ""], ["TODAY", "Today", now, now], ...days];
}

/** Which choice are these days? "OWN" if it is none of them. */
export function findChoice(choices, from, to) {
  return choices.find((choice) => choice[2] === from && choice[3] === to)?.[0] ?? OWN_DAYS;
}
