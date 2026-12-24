import { addDays } from "./period.js";

/**
 * How much more than before, in percent. null: there was nothing before, so we cannot compare.
 * growth(150, 100) -> 50
 */
export function growth(now, before) {
  return before === 0 ? null : Math.round(((now - before) / before) * 1000) / 10;
}

/** share(1, 4) -> 25 */
export function share(part, whole) {
  return whole === 0 ? 0 : Math.round((part / whole) * 100);
}

export const STEP_TITLES = { DAY: "Daily", WEEK: "Weekly", MONTH: "Monthly" };

/**
 * Puts the days of a week (Monday to Sunday) or of a month together.
 * @param {{day: string, revenue: number, orders: number, purchases: number}[]} days
 * @param {"DAY" | "WEEK" | "MONTH"} step
 * @returns {{from: string, to: string, revenue: number, orders: number, purchases: number}[]}
 */
export function groupDays(days, step) {
  const groups = new Map();
  for (const { day, revenue, orders, purchases } of days) {
    const key = findGroup(day, step);
    const group = groups.get(key) ?? { from: day, to: day, revenue: 0, orders: 0, purchases: 0 };
    group.to = day;
    group.revenue += revenue;
    group.orders += orders;
    group.purchases += purchases;
    groups.set(key, group);
  }
  return [...groups.values()];
}

function findGroup(day, step) {
  if (step === "MONTH") return day.slice(0, 7);
  if (step === "WEEK") return addDays(day, -((new Date(day).getUTCDay() + 6) % 7)); // the Monday before
  return day;
}

/**
 * The lines behind the chart: 0 and four round numbers. The last one is at least as big as the highest value.
 * findTicks(6240) -> [0, 2000, 4000, 6000, 8000]
 */
export function findTicks(highest) {
  const smallest = Math.max(highest, 4) / 4;
  const power = 10 ** Math.floor(Math.log10(smallest)); // 1, 10, 100, ...
  const step = [1, 2, 2.5, 5, 10].map((number) => number * power).find((number) => number >= smallest);
  return [0, 1, 2, 3, 4].map((number) => number * step);
}

/**
 * The 8 order statuses are too many for one chart, so we show 5 groups.
 * The colours are tested for colour-blind people in this order. Do not change the order.
 */
const ORDER_GROUPS = [
  { title: "Delivered", color: "var(--chart-1)", statuses: ["DELIVERED"] },
  { title: "Shipped", color: "var(--chart-2)", statuses: ["SHIPPED"] },
  { title: "To pack", color: "var(--chart-3)", statuses: ["CONFIRMED"] },
  { title: "Not paid yet", color: "var(--chart-4)", statuses: ["PLACED", "STOCK_RESERVED"] },
  { title: "Cancelled", color: "var(--chart-5)", statuses: ["CANCELLED", "REFUND_PENDING", "REFUNDED"] },
];

/** @param {Record<string, number>} statuses for example { SHIPPED: 3 }. A status without orders is missing. */
export function groupStatuses(statuses) {
  return ORDER_GROUPS.map((group) => ({
    ...group,
    count: group.statuses.reduce((sum, status) => sum + (statuses[status] ?? 0), 0),
  }));
}

const SOURCE_TITLES = {
  DIRECT: "Direct",
  SEARCH: "Search engines",
  SOCIAL: "Social media",
  ADS: "Adverts",
  EMAIL: "Email",
  OTHER: "Other websites",
};

/** The biggest source first. @param {Record<string, number>} sources for example { DIRECT: 12 } */
export function listSources(sources) {
  const total = Object.values(sources).reduce((sum, count) => sum + count, 0);
  return Object.entries(SOURCE_TITLES)
    .map(([source, title]) => ({ title, count: sources[source] ?? 0, percent: share(sources[source] ?? 0, total) }))
    .sort((a, b) => b.count - a.count);
}

/** A text for Excel. Only dates and numbers, so nothing needs quotes. */
export function toCsv(groups) {
  const lines = groups.map(({ from, to, orders, purchases, revenue }) =>
    [from, to, orders, purchases, revenue.toFixed(2)].join(","),
  );
  return ["First day,Last day,Orders,Paid orders,Revenue in rupees", ...lines].join("\r\n");
}
