import { STATUS_TITLES } from "../orders/statusTexts.js";
import { addDays } from "./dashboard/period.js";
import { ORDER_GROUPS } from "./dashboard/reportMath.js";

const LONGEST_REPORT = 366; // days. The same number is in ReportPeriod.java

/**
 * The days of the charts are the days of the list. Without days, they are the last 30.
 * If one day is missing, the charts end today, or they have 30 days until the last day.
 * @param {string} [from] the first day, for example "2026-12-01"
 * @param {string} [to] the last day
 * @param {string} now the day of today
 * @returns {{from: string, to: string} | null} null: the last day is before the first one
 */
export function chooseChartDays(from, to, now) {
  const last = to || (from > now ? from : now);
  const first = from || addDays(last, -29);
  if (first > last) {
    return null;
  }
  const earliest = addDays(last, 1 - LONGEST_REPORT);
  return { from: first < earliest ? earliest : first, to: last };
}

/**
 * One bar for each status that has orders, on the way from "placed" to "delivered". The longest bar is 100% wide.
 * A status has the colour of its group on the dashboard.
 * @param {Record<string, number>} statuses for example { SHIPPED: 3 }
 */
export function listStatusBars(statuses) {
  const highest = Math.max(...Object.values(statuses), 1);
  return Object.entries(STATUS_TITLES)
    .filter(([status]) => statuses[status] > 0)
    .map(([status, title]) => ({
      status,
      title,
      count: statuses[status],
      color: ORDER_GROUPS.find((group) => group.statuses.includes(status)).color,
      width: (statuses[status] / highest) * 100,
    }));
}
