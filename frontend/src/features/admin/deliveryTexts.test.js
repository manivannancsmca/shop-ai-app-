import { expect, test } from "vitest";
import { formatHour, formatWeekdays } from "./deliveryTexts.js";

test("hours are written as in the emails", () => {
  expect([6, 11, 12, 13, 22].map(formatHour)).toEqual(["6 am", "11 am", "12 pm", "1 pm", "10 pm"]);
});

test("days in a row are short", () => {
  expect(formatWeekdays(["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"])).toBe("Mon to Sat");
  expect(formatWeekdays(["MONDAY", "WEDNESDAY", "FRIDAY"])).toBe("Mon, Wed, Fri");
  expect(formatWeekdays(["FRIDAY", "SATURDAY"])).toBe("Fri, Sat");
  expect(formatWeekdays(["TUESDAY"])).toBe("Tue");
});
