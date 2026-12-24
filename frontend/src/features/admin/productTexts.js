export const PRODUCT_STATUS_TITLES = { DRAFT: "Draft", PUBLISHED: "Published", RETIRED: "Retired" };

/** The colour of the badge. A status without a tone is grey. */
export const PRODUCT_STATUS_TONES = { DRAFT: "warning", PUBLISHED: "success" };

/**
 * { Weight: "1.3 kg" } -> "Weight: 1.3 kg", one line for each specification
 * @param {Record<string, string>} specifications
 */
export function writeSpecifications(specifications) {
  return Object.entries(specifications)
    .map(([name, value]) => `${name}: ${value}`)
    .join("\n");
}

/**
 * The other direction: text -> object
 * @param {string} text
 */
export function readSpecifications(text) {
  const specifications = {};
  for (const line of text.split("\n")) {
    if (line.trim() === "") {
      continue;
    }
    const position = line.indexOf(":");
    const name = line.slice(0, position).trim();
    const value = line.slice(position + 1).trim();
    if (position === -1 || !name || !value) {
      throw new Error(`Please write "${line.trim()}" like this: Weight: 1.3 kg`);
    }
    if (Object.hasOwn(specifications, name)) {
      throw new Error(`The specification "${name}" is there twice.`);
    }
    specifications[name] = value;
  }
  return specifications;
}
