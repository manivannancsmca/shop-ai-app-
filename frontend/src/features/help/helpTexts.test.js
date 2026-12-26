import { expect, test } from "vitest";
import { findSections, helpIcon } from "./helpTexts.js";

const DOCUMENTS = [
  { id: 1, title: "Payment", sections: [
    { title: "", text: "This page explains how you pay." },
    { title: "Invoice", text: "You get it by email. A refund is not on it." },
  ] },
  { id: 2, title: "Returns", sections: [{ title: "Refund after a return", text: "The bank needs 5 days." }] },
];

const titles = (search) => findSections(DOCUMENTS, search).map(({ title }) => title);

test("finds sections, and those with the words in the title come first", () => {
  expect(titles("refund")).toEqual(["Refund after a return", "Invoice"]);
  expect(titles("REFUNDS  bank")).toEqual(["Refund after a return"]);
});

test("a text without a heading has the title of its page", () => {
  expect(findSections(DOCUMENTS, "explains")).toEqual([
    { documentId: 1, documentTitle: "Payment", index: 0, title: "Payment", text: "This page explains how you pay." },
  ]);
});

test("finds nothing for an empty search or an unknown word", () => {
  expect(titles("  ")).toEqual([]);
  expect(titles("bicycle")).toEqual([]);
});

test("has an icon for every title", () => {
  expect(helpIcon("Delivery times")).toBe("truck");
  expect(helpIcon("Something else")).toBe("document");
});
