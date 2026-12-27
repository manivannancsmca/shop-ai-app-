import { expect, test } from "vitest";
import { isWaiting } from "./supportTexts.js";

test("only the last text of a conversation decides if it waits", () => {
  const answered = { status: "ANSWERED" };
  const open = { status: "OPEN" };

  expect(isWaiting({ ...open, followUps: [] })).toBe(true);
  expect(isWaiting({ ...answered, followUps: [] })).toBe(false);
  expect(isWaiting({ ...answered, followUps: [answered, open] })).toBe(true);
  expect(isWaiting({ ...answered, followUps: [answered] })).toBe(false);
});
