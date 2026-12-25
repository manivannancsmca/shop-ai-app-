import { expect, test } from "vitest";
import { describeVoiceError, joinText } from "./voice.js";

test("joins the parts of the speech", () => {
  expect(joinText([[{ transcript: "do you have" }], [{ transcript: " fresh milk " }]])).toBe("do you have fresh milk");
  expect(joinText([])).toBe("");
});

test("a very long speech is cut like a written question", () => {
  expect(joinText([[{ transcript: "a".repeat(900) }]])).toHaveLength(500);
});

test("the customer reads what to do", () => {
  expect(describeVoiceError("not-allowed")).toContain("allow");
  expect(describeVoiceError("network")).toContain("write your question");
  expect(describeVoiceError("aborted")).toBe(null);
});
