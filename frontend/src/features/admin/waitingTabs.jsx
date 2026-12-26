import { formatNumber } from "../../shared/formatters.js";
import { useWaitingWork } from "./waitingWork.js";

/**
 * Puts the number of waiting things into the tabs of a list. The bell has already loaded the numbers, so this is no extra call.
 * @param {[string, string][]} tabs a tab is [value, title]
 * @param {(tab: string) => string} findLink the address of a tab, the same as in waitingWork.js
 */
export function useWaitingTabs(tabs, findLink) {
  const waiting = new Map(useWaitingWork().map(({ link, total }) => [link, total]));
  return tabs.map(([tab, title]) => {
    const total = waiting.get(findLink(tab));
    return [tab, total > 0 ? <TabTitle title={title} total={total} /> : title];
  });
}

function TabTitle({ title, total }) {
  return (
    <>
      {title} <span className="menu-count">{formatNumber(total)}</span>
    </>
  );
}
