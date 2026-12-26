import { addDays } from "./dashboard/period.js";

/** Adds up all lines of a table. @param {{answers: number, inputTokens: number, outputTokens: number, cost: number}[]} sums */
export function addUsage(sums) {
  const total = { answers: 0, inputTokens: 0, outputTokens: 0, cost: 0 };
  for (const sum of sums) {
    for (const key of Object.keys(total)) {
      total[key] += sum[key];
    }
  }
  return total;
}

/**
 * The server sends only the days with answers, the newest first. The chart needs every day, the oldest first.
 * @param {{name: string}[]} sums the name is a day like "2026-12-24"
 * @param {number} count how many days, with today
 * @param {string} now the day of today
 */
export function fillDays(sums, count, now) {
  const byDay = new Map(sums.map((sum) => [sum.name, sum]));
  return Array.from({ length: count }, (_, index) => {
    const name = addDays(now, index - count + 1);
    return byDay.get(name) ?? { name, ...addUsage([]) };
  });
}
