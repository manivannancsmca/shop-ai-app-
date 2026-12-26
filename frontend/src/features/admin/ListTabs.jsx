import { formatNumber } from "../../shared/formatters.js";
import { useChosenInView } from "./useChosenInView.js";

/**
 * @param {{tabs: [string, string, number?][], chosen: string, onChoose: (tab: string) => void, label?: string}} props
 *   a tab is [value, title, how many things wait there]. See useWaitingTabs for the number
 */
export function ListTabs({ tabs, chosen, onChoose, label = "Status" }) {
  const row = useChosenInView(chosen);
  return (
    <div className="list-tabs" role="group" aria-label={label} ref={row}>
      {tabs.map(([tab, title, waiting]) => (
        <button key={tab} aria-pressed={tab === chosen} onClick={() => onChoose(tab)}>
          {title}
          {waiting > 0 && <span className="menu-count">{formatNumber(waiting)}</span>}
        </button>
      ))}
    </div>
  );
}
