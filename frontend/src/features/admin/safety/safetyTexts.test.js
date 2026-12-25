import { expect, test } from "vitest";
import { countAreas } from "./safetyTexts.js";

test("counts the results of each area", () => {
  const results = [
    { area: "SAFETY", problem: "" },
    { area: "RULES", problem: "" },
    { area: "RULES", problem: "The text does not have: 10 days" },
  ];
  expect(countAreas(results)).toEqual([
    { area: "RULES", passed: 1, total: 2 },
    { area: "SAFETY", passed: 1, total: 1 },
  ]);
});
