import { expect, test } from "vitest";
import { noteForAdmin, writeDelay } from "./sagaTexts.js";

test("only a long delay is shown", () => {
  const event = (savedAt) => ({ occurredAt: "2026-12-25T10:00:00.500Z", savedAt });

  expect(writeDelay(event("2026-12-25T10:00:02Z"))).toBeNull();
  expect(writeDelay(event("2026-12-25T10:00:45.500Z"))).toBe("arrived 45 seconds later");
  expect(writeDelay(event("2026-12-25T10:05:00.500Z"))).toBe("arrived 5 minutes later");
  expect(writeDelay(event("2026-12-25T13:00:00.500Z"))).toBe("arrived 3 hours later");
});

test("an admin does not read that they cancelled the order", () => {
  expect(noteForAdmin("You cancelled the order.")).toBe("The customer cancelled the order.");
  expect(noteForAdmin("The order was not paid in time.")).toBe("The order was not paid in time.");
  expect(noteForAdmin(null)).toBeNull();
});
