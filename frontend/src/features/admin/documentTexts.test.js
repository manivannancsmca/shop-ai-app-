import { expect, test } from "vitest";
import { documentStatus } from "./documentTexts.js";

test("the status says what customers can read", () => {
  expect(documentStatus({ version: 1, publishedVersion: null })).toBe("Not published");
  expect(documentStatus({ version: 2, publishedVersion: 2 })).toBe("Published");
  expect(documentStatus({ version: 3, publishedVersion: 2 })).toBe("Changed. Customers read version 2");
});
