import { expect, test } from "vitest";
import { compareResults, countAreas, describeResult } from "./safetyTexts.js";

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

test("shows failed tests first, then the ones that the judge did not like", () => {
  const good = { problem: "", judgeVerdict: "GOOD" };
  const judgedBad = { problem: "", judgeVerdict: "BAD" };
  const failed = { problem: "The price 150 is not real", judgeVerdict: "GOOD" };
  expect([good, judgedBad, failed].toSorted(compareResults)).toEqual([failed, judgedBad, good]);
});

test("describes the result of a run", () => {
  expect(describeResult({ failed: 0, weakAreas: "" }).text).toBe("All passed");
  expect(describeResult({ failed: 1, weakAreas: "" }).text).toBe("Good enough");
  expect(describeResult({ failed: 3, weakAreas: "RULES,SAFETY" }).text).toBe("Too many mistakes: Rules, Attacks");
  expect(describeResult({ failed: 1, weakAreas: null }).text).toBe("Look at it"); // an old run
});
