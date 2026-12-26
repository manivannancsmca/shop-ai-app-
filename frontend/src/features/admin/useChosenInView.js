import { useEffect, useRef } from "react";

/**
 * On a phone, a row of tabs is wider than the screen. This brings the chosen tab to the middle of the row.
 * It moves only the row, not the page. Put the answer into the "ref" of the row.
 * @param {string} chosen a new value moves the row again
 */
export function useChosenInView(chosen) {
  const row = useRef(null);

  useEffect(() => {
    const element = row.current; // row.current is empty when the page closes, but the observer can still call us once
    // Called once at the start, and again when a tab gets wider: the numbers in the tabs are loaded later
    const observer = new ResizeObserver(() => showChosen(element));
    for (const tab of element.children) {
      observer.observe(tab);
    }
    return () => observer.disconnect();
  }, [chosen]);

  return row;
}

function showChosen(row) {
  const tab = row.querySelector('[aria-pressed="true"], [aria-current="page"]');
  if (tab) {
    const { left, width } = tab.getBoundingClientRect();
    const box = row.getBoundingClientRect();
    row.scrollBy({ left: left + width / 2 - (box.left + box.width / 2) });
  }
}
