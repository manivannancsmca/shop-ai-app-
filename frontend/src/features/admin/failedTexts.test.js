import { expect, test } from "vitest";
import { describeMany, findSubject } from "./failedTexts.js";

test("the key of a message leads to the order or the product", () => {
  expect(findSubject({ topic: "payment.events.v1", key: "10004" }).page).toBe("/admin/orders/10004");
  expect(findSubject({ topic: "product.events.v1", key: "7" }).page).toBe("/admin/products/7");
  expect(findSubject({ topic: "ai.usage.v1", key: "7" })).toBeNull();
  expect(findSubject({ topic: "order.events.v1", key: null })).toBeNull();
});

test("the result says if more messages are waiting", () => {
  expect(describeMany("Sent again", { done: 1, left: 0 })).toBe("Sent again: 1 message.");
  expect(describeMany("Sent again", { done: 100, left: 20 })).toBe("Sent again: 100 messages. 20 more are waiting, so click once more.");
});
