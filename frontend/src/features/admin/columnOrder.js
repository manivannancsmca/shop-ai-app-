/** How the two directions of a column are called: [small first, big first] */
export const DIRECTIONS = {
  text: ["A to Z", "Z to A"],
  number: ["lowest first", "highest first"],
  date: ["oldest first", "newest first"],
  group: ["grouped", "grouped, the other way round"], // for example a status: the same ones are together
};

/**
 * What the next click on the head of a column does. The first click shows what an admin mostly wants: the newest day,
 * the highest number, or the letter A. The second click turns it around, and the third one gives the usual order back.
 * @param {{sort: string, kind: string}} column
 * @param {{sort?: string, desc?: boolean}} options the order now
 * @returns {{sort: string, desc: boolean}} for the address. An empty sort is the usual order
 */
export function nextOrder(column, { sort, desc = false }) {
  const startsWithBig = column.kind === "number" || column.kind === "date";
  if (sort !== column.sort) return { sort: column.sort, desc: startsWithBig };
  if (desc === startsWithBig) return { sort: column.sort, desc: !desc };
  return { sort: "", desc: false };
}
