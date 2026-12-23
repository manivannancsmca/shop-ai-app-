import { expect, test } from "vitest";
import { readSpecifications, writeSpecifications } from "./productTexts.js";

test("specifications can be written as text and read again", () => {
  const specifications = { Weight: "1.3 kg", Ports: "USB-C: 2, HDMI: 1" };
  expect(readSpecifications(writeSpecifications(specifications))).toEqual(specifications);
});

test("empty lines are fine, but a line without a name or a value is not", () => {
  expect(readSpecifications("\nWeight: 1.3 kg\n\n")).toEqual({ Weight: "1.3 kg" });
  expect(() => readSpecifications("very light")).toThrow("very light");
  expect(() => readSpecifications("Weight:")).toThrow("Weight:");
});

test("the same name twice is an error, so no value gets lost", () => {
  expect(() => readSpecifications("Weight: 1 kg\nWeight: 2 kg")).toThrow("twice");
});
