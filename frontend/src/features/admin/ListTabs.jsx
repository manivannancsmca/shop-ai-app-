/** @param {{tabs: [string, string][], chosen: string, onChoose: (tab: string) => void, label?: string}} props a tab is [value, title] */
export function ListTabs({ tabs, chosen, onChoose, label = "Status" }) {
  return (
    <div className="list-tabs" role="group" aria-label={label}>
      {tabs.map(([tab, title]) => (
        <button key={tab} aria-pressed={tab === chosen} onClick={() => onChoose(tab)}>
          {title}
        </button>
      ))}
    </div>
  );
}
