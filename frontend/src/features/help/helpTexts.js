const ICONS = [
  [/deliver|shipping/i, "truck"],
  [/pay|price|coupon/i, "rupee"],
  [/return|refund/i, "return"],
  [/warrant|fresh|promise|safe/i, "shield"],
];

/** The admin chooses the titles, so there is also an icon for all the others. */
export function helpIcon(title) {
  return ICONS.find(([words]) => words.test(title))?.[1] ?? "document";
}

/** The id of a section on its page, for links like /help/3#part-2 */
export function sectionId(index) {
  return `part-${index}`;
}

/**
 * The sections that have all the words. A section with the words in its title comes first.
 * @param {{id: number, title: string, sections: {title: string, text: string}[]}[]} documents
 * @param {string} search
 * @returns {{documentId: number, documentTitle: string, index: number, title: string, text: string}[]}
 */
export function findSections(documents, search) {
  const words = search.toLowerCase().split(/\s+/).filter(Boolean).map(withoutPlural);
  if (words.length === 0) {
    return [];
  }
  const hasAll = (text) => words.every((word) => text.toLowerCase().includes(word));
  const found = documents.flatMap((document) =>
    document.sections
      .map(({ title, text }, index) => ({
        documentId: document.id, documentTitle: document.title, index, title: title || document.title, text,
      }))
      .filter((section) => hasAll(`${document.title} ${section.title} ${section.text}`)),
  );
  return [...found.filter(({ title }) => hasAll(title)), ...found.filter(({ title }) => !hasAll(title))];
}

/** "refunds" also finds "refund" */
function withoutPlural(word) {
  return word.length > 3 ? word.replace(/s$/, "") : word;
}
