/** The same cities as in BigCity.java. */
export const CITIES = {
  AHMEDABAD: "Ahmedabad",
  BENGALURU: "Bengaluru",
  CHENNAI: "Chennai",
  DELHI: "Delhi",
  HYDERABAD: "Hyderabad",
  KOLKATA: "Kolkata",
  MUMBAI: "Mumbai",
  PUNE: "Pune",
};

/** Without Sunday: the help document says that we do not deliver then. */
export const WEEKDAYS = {
  MONDAY: "Mon",
  TUESDAY: "Tue",
  WEDNESDAY: "Wed",
  THURSDAY: "Thu",
  FRIDAY: "Fri",
  SATURDAY: "Sat",
};

const ORDER = Object.keys(WEEKDAYS);

/** 13 -> "1 pm" */
export function formatHour(hour) {
  return `${hour % 12 === 0 ? 12 : hour % 12} ${hour < 12 ? "am" : "pm"}`;
}

/** ["MONDAY", "TUESDAY", "WEDNESDAY"] -> "Mon to Wed", and ["MONDAY", "FRIDAY"] -> "Mon, Fri" */
export function formatWeekdays(weekdays) {
  const first = ORDER.indexOf(weekdays[0]);
  const isRow = weekdays.length > 2 && weekdays.every((day, index) => ORDER[first + index] === day);
  return isRow
    ? `${WEEKDAYS[weekdays[0]]} to ${WEEKDAYS[weekdays.at(-1)]}`
    : weekdays.map((day) => WEEKDAYS[day]).join(", ");
}
