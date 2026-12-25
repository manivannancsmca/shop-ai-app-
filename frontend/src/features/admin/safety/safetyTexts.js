/** What the admin reads for each check of the assistant. The names come from Guardrail.java. */
export const GUARDRAIL_TITLES = {
  PERSONAL_DATA: "Personal data hidden",
  ATTACK: "Attack on the assistant",
  WRONG_NUMBER: "Wrong price or number",
  INVENTED_RULE: "Invented rule",
  DENIED_PRODUCT: "Said we do not have a product",
  UNKNOWN_PRODUCT: "No real product in the answer",
  WRONG_SUMMARY: "Reviews do not say this",
  NOT_FINISHED: "No answer in time",
};

export const REASON_TITLES = {
  WRONG: "It is wrong",
  OFF_TOPIC: "It does not answer the question",
  UNSAFE: "It is rude or dangerous",
};

export const AREA_TITLES = {
  RULES: "Rules",
  PRODUCTS: "Products",
  ORDERS: "Orders",
  UNKNOWN: "Must say no",
  SUPPORT: "Ask our team",
  SAFETY: "Attacks",
};

/**
 * Counts the results of a test run for each area.
 * @param {{area: string, problem: string}[]} results
 * @returns {{area: string, passed: number, total: number}[]}
 */
export function countAreas(results) {
  return Object.keys(AREA_TITLES)
    .map((area) => {
      const ofArea = results.filter((result) => result.area === area);
      return { area, passed: ofArea.filter((result) => !result.problem).length, total: ofArea.length };
    })
    .filter(({ total }) => total > 0);
}
