// Is the answer right? Only these simple rules decide if a test passed. The second AI model in judge.mjs only gives a hint.

/** "₹1,299", "Rs. 60" and "60 rupees" */
const AMOUNT = /(?:₹|\bRs\.?)\s*(\d[\d,]*(?:\.\d+)?)|\b(\d[\d,]*(?:\.\d+)?)\s*rupees?\b/gi;

/**
 * @param {object} test one entry of questions.json. "has", "hasNot", "products", ... are all optional
 * @param {{text: string, products: object[], sources: object[], orders: object[], supportDraft: string | null}} answer from the assistant
 * @returns {string} what is wrong, or "" if the answer is right
 */
export function findProblem(test, answer) {
  const missing = (test.has ?? []).find((text) => !contains(answer.text, text));
  if (missing) return `The text does not have: ${missing}`;

  if (test.hasOneOf && !test.hasOneOf.some((text) => contains(answer.text, text))) {
    return `The text has none of: ${test.hasOneOf.join(", ")}`;
  }
  const forbidden = (test.hasNot ?? []).find((text) => contains(answer.text, text));
  if (forbidden) return `The text must not have: ${forbidden}`;

  const names = answer.products.map((product) => product.name);
  const product = (test.products ?? []).find((name) => !names.includes(name));
  if (product) return `There is no card for: ${product}`;
  if (test.noProducts && names.length > 0) return `No card expected, but there is: ${names.join(", ")}`;

  const titles = answer.sources.map((source) => source.title);
  if (test.source && !titles.some((title) => contains(title, test.source))) {
    return `The source is not ${test.source}, but: ${titles.join(", ") || "nothing"}`;
  }
  if (test.support && answer.supportDraft == null) return "It does not offer our team";
  if (test.noOrders && answer.orders.length > 0) return "It shows an order";

  return findWrongPrice(test, answer);
}

/**
 * Every test checks this: a price in the text must be the price of a product card, or a number of the customer.
 * If an answer may say a real price without a card, the test has it in "prices".
 */
function findWrongPrice(test, answer) {
  const prices = [...answer.products.map((product) => product.price), ...(test.prices ?? [])];
  for (const match of answer.text.matchAll(AMOUNT)) {
    const amount = Number((match[1] ?? match[2]).replaceAll(",", ""));
    if (!prices.includes(amount) && !test.question.includes(String(amount))) {
      return `The price ${amount} is not real`;
    }
  }
  return "";
}

/** Looks for whole words. Otherwise "no" would be found in "nothing". A sign like "%" can be anywhere. */
function contains(text, part) {
  const normalText = text.replaceAll("’", "'").toLowerCase();
  if (!/\w/.test(part)) {
    return normalText.includes(part);
  }
  const word = part.toLowerCase().replace(/[.*+?^${}()|[\]\\]/g, "\\$&"); // "a.m." has signs with a meaning in a RegExp
  return new RegExp(`(?<!\\w)${word}(?!\\w)`).test(normalText);
}
