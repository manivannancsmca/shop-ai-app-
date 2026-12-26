import { useState } from "react";

/**
 * A chart with one column for each entry. Point at a column, or use the arrow keys, to read it.
 * @param {object} props
 * @param {string} props.label what the chart shows, for a screen reader
 * @param {{key: string, value: number, day: string, tip: React.ReactNode, mark?: string}[]} props.columns
 *   "day" is the text below the column, "tip" is the text in the small window, "mark" is a text above the column
 * @param {number[]} props.ticks the numbers of the lines, see findTicks
 * @param {(tick: number) => string} props.formatTick
 */
export function ColumnChart({ label, columns, ticks, formatTick }) {
  const [selected, setSelected] = useState(null); // the position in the list, or null
  const last = columns.length - 1;
  const labelStep = Math.ceil(columns.length / 7); // 30 dates do not fit

  function selectWithKeys(event) {
    if (event.key === "ArrowLeft") setSelected(Math.max((selected ?? last + 1) - 1, 0));
    if (event.key === "ArrowRight") setSelected(Math.min((selected ?? -1) + 1, last));
    if (event.key === "Escape") setSelected(null);
  }

  function leave(event) {
    // After a tap, the finger "leaves" at once. Then the numbers stay, until the admin taps something else
    if (event.pointerType === "mouse") setSelected(null);
  }

  return (
    <div className="ai-chart" tabIndex={0} role="group" aria-label={`${label}. Use the left and right arrow keys to read it.`}
      onKeyDown={selectWithKeys} onBlur={() => setSelected(null)} onPointerLeave={leave}>
      <div className="ai-chart-lines" aria-hidden="true">
        {ticks.toReversed().map((tick) => (
          <span key={tick}>{formatTick(tick)}</span>
        ))}
      </div>
      <div className="ai-columns" aria-hidden="true">
        {columns.map(({ key, value, day, mark }, index) => {
          const height = `${(value / ticks.at(-1)) * 100}%`;
          const place = (last - index) / labelStep; // a whole number: this column gets a date
          return (
            // --at goes from 0 to 1. charts.css uses it, so that the columns grow one after the other
            <div key={key} className={index === selected ? "ai-column selected" : "ai-column"} style={{ "--at": index / columns.length }}
              onPointerEnter={() => setSelected(index)} onPointerDown={() => setSelected(index)}>
              <span className="ai-column-bar" style={{ height }} />
              {mark && <span className="ai-column-mark" style={{ bottom: height }}>{mark}</span>}
              {Number.isInteger(place) && <span className={place % 2 === 0 ? "ai-column-day" : "ai-column-day second"}>{day}</span>}
            </div>
          );
        })}
      </div>
      {/* role="status": a screen reader reads the new text */}
      <div role="status" className="ai-chart-status">
        {columns[selected] && (
          <p className="chart-tip" style={{ left: `clamp(5.5rem, ${((selected + 0.5) / columns.length) * 100}%, 100% - 5.5rem)` }}>
            {columns[selected].tip}
          </p>
        )}
      </div>
    </div>
  );
}
