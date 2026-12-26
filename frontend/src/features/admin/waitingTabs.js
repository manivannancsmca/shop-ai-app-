import { useWaitingWork } from "./waitingWork.js";

/**
 * Puts the number of waiting things into the tabs of a list. The bell has already loaded the numbers, so this is no extra call.
 * @param {[string, string][]} tabs a tab is [value, title]
 * @param {(tab: string) => string} findLink the address of a tab, the same as in waitingWork.js
 * @returns {[string, string, number?][]} a tab where work can wait has the number too. It is 0 until the number is loaded
 */
export function useWaitingTabs(tabs, findLink) {
  const waiting = new Map(useWaitingWork().map(({ link, total }) => [link, total ?? 0]));
  return tabs.map(([tab, title]) => [tab, title, waiting.get(findLink(tab))]);
}
