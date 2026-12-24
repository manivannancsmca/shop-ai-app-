import { expect, test } from "vitest";
import { addDays, readPeriod } from "./period.js";

const read = (text, now = "2026-12-24") => readPeriod(new URLSearchParams(text), now);

test("adds days over the end of a year and of February", () => {
  expect(addDays("2026-12-31", 1)).toBe("2027-01-01");
  expect(addDays("2028-03-01", -1)).toBe("2028-02-29");
});

test("today is one of the last 7 days", () => {
  expect(read("period=LAST_7")).toEqual({ name: "LAST_7", from: "2026-12-18", to: "2026-12-24" });
});

test("last month in January is December", () => {
  expect(read("period=LAST_MONTH", "2027-01-15")).toEqual({ name: "LAST_MONTH", from: "2026-12-01", to: "2026-12-31" });
});

test("reads the days that the admin chose", () => {
  expect(read("period=OWN&from=2026-12-01&to=2026-12-10")).toEqual({ name: "OWN", from: "2026-12-01", to: "2026-12-10" });
});

test("shows 30 days if the address says nothing or something wrong", () => {
  const last30 = { name: "LAST_30", from: "2026-11-25", to: "2026-12-24" };
  expect(read("")).toEqual(last30);
  expect(read("period=XY")).toEqual(last30);
  expect(read("period=OWN&from=2026-12-01")).toEqual(last30);
});
