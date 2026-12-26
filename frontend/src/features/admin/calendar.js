// The months of the calendar. A month is a text like "2026-12", and a day a text like "2026-12-24".

/** addMonths("2026-12", 1) -> "2027-01" */
export function addMonths(month, count) {
  const date = new Date(`${month}-01`);
  date.setUTCMonth(date.getUTCMonth() + count);
  return date.toISOString().slice(0, 7);
}

/** All days of a month. */
export function daysOf(month) {
  const lastDay = new Date(`${addMonths(month, 1)}-01`);
  lastDay.setUTCDate(0);
  return Array.from({ length: lastDay.getUTCDate() }, (_, index) => `${month}-${String(index + 1).padStart(2, "0")}`);
}

/** The column of a day, from 1 for Monday to 7 for Sunday. */
export function columnOf(day) {
  return new Date(day).getUTCDay() || 7;
}

/** The same day in another month, or its last day: 31 January -> 28 February */
export function sameDayIn(month, day) {
  const days = daysOf(month);
  return days[Math.min(Number(day.slice(8)), days.length) - 1];
}

/** The nearest day that can be chosen. */
export function limitDay(day, min, max) {
  if (min && day < min) return min;
  if (max && day > max) return max;
  return day;
}
