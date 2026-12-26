import { describe, expect, it } from "vitest";
import { addUsage, fillDays } from "./aiUsage.js";

const line = (name, answers) => ({ name, answers, inputTokens: answers * 100, outputTokens: answers * 10, cost: 0.5 });

describe("addUsage", () => {
  it("adds up every number", () => {
    expect(addUsage([line("a", 2), line("b", 3)])).toEqual({ answers: 5, inputTokens: 500, outputTokens: 50, cost: 1 });
  });

  it("is 0 without lines", () => {
    expect(addUsage([])).toEqual({ answers: 0, inputTokens: 0, outputTokens: 0, cost: 0 });
  });
});

describe("fillDays", () => {
  it("adds the days without answers, and starts with the oldest", () => {
    const days = fillDays([line("2027-01-01", 4), line("2026-12-30", 2)], 3, "2027-01-01");
    expect(days.map(({ name, answers }) => [name, answers])).toEqual([
      ["2026-12-30", 2],
      ["2026-12-31", 0],
      ["2027-01-01", 4],
    ]);
  });
});
