/**
 * The page numbers to show: the first, the last, and the ones around the open page. null is a gap ("...").
 * pageNumbers(5, 20) -> [0, null, 4, 5, 6, null, 19]
 * @param {number} page the first page is 0
 * @param {number} pages how many there are
 */
export function pageNumbers(page, pages) {
  const from = Math.max(1, Math.min(page - 1, pages - 5));
  const to = Math.min(pages - 2, Math.max(page + 1, 4));
  const numbers = [0];
  // A gap of only one page would be silly, so we show this page
  if (from > 1) numbers.push(from === 2 ? 1 : null);
  for (let number = from; number <= to; number++) numbers.push(number);
  if (to < pages - 2) numbers.push(to === pages - 3 ? pages - 2 : null);
  if (pages > 1) numbers.push(pages - 1);
  return numbers;
}

/**
 * The page that the admin wrote. "3" is page 2, because the first page is 0. Too big is the last page.
 * @param {string} text
 * @param {number} pages how many there are
 * @returns {number | null} null if the text is not a number
 */
export function readPage(text, pages) {
  if (!/^\d+$/.test(text.trim())) {
    return null;
  }
  return Math.min(Math.max(Number(text), 1), pages) - 1;
}
