import { expect, test } from "vitest";
import { splitTyped } from "./typedLetters.js";

test("the typed beginning of a word is found", () => {
  expect(splitTyped("Fresh Milk", "mi")).toEqual([["Fresh ", false], ["Mi", true], ["lk", false]]);
});

test("the typed words can be in another order", () => {
  expect(splitTyped("Fresh Milk", "milk f")).toEqual([["F", true], ["resh ", false], ["Milk", true]]);
});

test("letters in the middle of a word do not count, and a typing mistake is not in the text", () => {
  expect(splitTyped("Fresh Milk", "esh")).toEqual([["Fresh ", false], ["Milk", false]]);
  expect(splitTyped("Fresh Tomatoes", "tomatto")).toEqual([["Fresh ", false], ["Tomatoes", false]]);
});
