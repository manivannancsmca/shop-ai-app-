/**
 * Splits a suggestion, so that the page can show the typed letters in bold.
 * "Fresh Milk" with "mi" gives [["Fresh ", false], ["Mi", true], ["lk", false]].
 * With a typing mistake there may be no typed letters in it, and then nothing is bold.
 * @param {string} text the suggestion
 * @param {string} typed
 * @returns {[string, boolean][]} parts of the text, and if they are typed
 */
export function splitTyped(text, typed) {
  const typedWords = typed.toLowerCase().split(/\s+/).filter(Boolean);
  const parts = [];
  for (const word of text.split(/(?<=\s)/)) { // a word and the space after it
    const found = typedWords.filter((typedWord) => word.toLowerCase().startsWith(typedWord));
    const length = Math.max(0, ...found.map((typedWord) => typedWord.length));
    if (length > 0) parts.push([word.slice(0, length), true]);
    if (length < word.length) parts.push([word.slice(length), false]);
  }
  return parts;
}
