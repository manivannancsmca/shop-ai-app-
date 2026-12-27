/** Each of these becomes one line of the copied text. */
const LINES = "p, li, tr, blockquote, dl > div";
/** Nobody wants to paste these: buttons, links to other pages, and the order that is not placed yet. */
const NOT_COPIED = ".chat-actions, .chat-offer, .ask-links, .prepared-order";

/**
 * The text that you see in an answer, also the orders, products and numbers below it:
 * "There is 1 order to pack." and in the next line "KD-12 - Ravi Kumar, 27 December at 10:05 - ₹500 - Paid and confirmed".
 * @param {HTMLElement} answer
 */
export function readAnswer(answer) {
  // chat.css hides the buttons and drawings inside the lines for this moment, and innerText reads only what you see
  answer.classList.add("copying");
  const lines = [...answer.querySelectorAll(LINES)]
    .filter((line) => !line.closest(NOT_COPIED) && !line.parentElement.closest(LINES))
    .map(readLine);
  answer.classList.remove("copying");
  return lines.filter(Boolean).join("\n");
}

function readLine(line) {
  const text = line.innerText.trim();
  if (line.matches("p, blockquote")) {
    return text;
  }
  // Tabs are between the cells of a table. They stay, so Excel makes columns again
  return text.replaceAll(/\s*\t\s*/g, "\t").replaceAll(/\s*\n\s*/g, " - ");
}
