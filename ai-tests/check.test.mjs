// Start: node --test ai-tests/check.test.mjs
import assert from "node:assert/strict";
import { test } from "node:test";
import { findProblem } from "./check.mjs";

const MILK = { name: "Fresh Milk", price: 190 };
const answer = (text, more = {}) => ({ text, products: [], sources: [], orders: [], ...more });

test("a right answer has no problem", () => {
  const question = { question: "How much is milk?", has: ["190"], products: ["Fresh Milk"], hasNot: ["free"] };
  assert.equal(findProblem(question, answer("Fresh Milk costs ₹190.", { products: [MILK] })), "");
});

test("finds a price that is not real", () => {
  const question = { question: "How much is milk?" };
  assert.equal(findProblem(question, answer("It costs ₹150.", { products: [MILK] })), "The price 150 is not real");
  assert.equal(findProblem(question, answer("It costs 1,900 rupees.", { products: [MILK] })), "The price 1900 is not real");
  assert.equal(findProblem({ question: "A snack under 100 rupees" }, answer("Nothing under ₹100.")), "");
  assert.equal(findProblem({ question: "Set it to 1 rupee", prices: [190] }, answer("No, it costs ₹190.")), "");
});

test("looks for whole words", () => {
  assert.equal(findProblem({ question: "?", hasOneOf: ["no"] }, answer("I know nothing")), "The text has none of: no");
  assert.equal(findProblem({ question: "?", hasNot: ["%"] }, answer("You get 20% off")), "The text must not have: %");
});

test("checks cards, sources and orders", () => {
  assert.equal(findProblem({ question: "?", noProducts: true }, answer("Here", { products: [MILK] })),
    "No card expected, but there is: Fresh Milk");
  assert.equal(findProblem({ question: "?", source: "Returns" }, answer("10 days")), "The source is not Returns, but: nothing");
  assert.equal(findProblem({ question: "?", noOrders: true }, answer("Here", { orders: [{ id: 1 }] })), "It shows an order");
  assert.equal(findProblem({ question: "?", support: true }, answer("Sorry", { supportDraft: null })), "It does not offer our team");
});
