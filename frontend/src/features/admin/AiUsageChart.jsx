import { useState } from "react";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { findTicks } from "./dashboard/reportMath.js";
import { formatDay } from "./dashboard/texts.js";
import { ListTabs } from "./ListTabs.jsx";

const VALUES = {
  answers: (day) => day.answers,
  tokens: (day) => day.inputTokens + day.outputTokens,
  cost: (day) => day.cost,
};
const TABS = [["answers", "Answers"], ["tokens", "Tokens"], ["cost", "Cost"]];

const shortNumber = new Intl.NumberFormat("en-IN", { notation: "compact", maximumFractionDigits: 2 });

/** One column for each day. Point at it, or use the arrow keys, to read all numbers of the day. */
export function AiUsageChart({ days }) {
  const [shown, setShown] = useState("answers");
  const [selected, setSelected] = useState(null); // the position in the list, or null
  const values = days.map(VALUES[shown]);
  const ticks = findTicks(Math.max(...values));
  const day = days[selected]; // undefined if nothing is selected
  const last = days.length - 1;
  const labelStep = Math.ceil(days.length / 7); // 30 dates do not fit

  function selectWithKeys(event) {
    if (event.key === "ArrowLeft") setSelected(Math.max((selected ?? last + 1) - 1, 0));
    if (event.key === "ArrowRight") setSelected(Math.min((selected ?? -1) + 1, last));
    if (event.key === "Escape") setSelected(null);
  }

  return (
    <section className="card ai-chart-card">
      <div className="ai-card-head">
        <h2>Usage by day</h2>
        <div className="segments">
          <ListTabs tabs={TABS} chosen={shown} onChoose={setShown} label="Numbers in the chart" />
        </div>
      </div>
      <div className="ai-chart" tabIndex={0} role="group"
        aria-label="Chart of the usage by day. Use the left and right arrow keys to read it."
        onKeyDown={selectWithKeys} onBlur={() => setSelected(null)} onPointerLeave={() => setSelected(null)}>
        <div className="ai-chart-lines" aria-hidden="true">
          {ticks.toReversed().map((tick) => (
            <span key={tick}>{(shown === "cost" ? "₹" : "") + shortNumber.format(tick)}</span>
          ))}
        </div>
        <div className="ai-columns" aria-hidden="true">
          {days.map(({ name }, index) => (
            <div key={name} className={index === selected ? "ai-column selected" : "ai-column"}
              onPointerEnter={() => setSelected(index)} onPointerDown={() => setSelected(index)}>
              <span className="ai-column-bar" style={{ height: `${(values[index] / ticks.at(-1)) * 100}%` }} />
              {(last - index) % labelStep === 0 && <span className="ai-column-day">{formatDay(name, false)}</span>}
            </div>
          ))}
        </div>
        {/* role="status": a screen reader reads the new text */}
        <div role="status" className="ai-chart-status">
          {day && (
            <p className="chart-tip" style={{ left: `clamp(5.5rem, ${((selected + 0.5) / days.length) * 100}%, 100% - 5.5rem)` }}>
              {formatDay(day.name)}
              <strong>{formatNumber(day.answers)} {day.answers === 1 ? "answer" : "answers"}</strong>
              {formatNumber(day.inputTokens + day.outputTokens)} tokens, {formatPrice(day.cost)}
            </p>
          )}
        </div>
      </div>
    </section>
  );
}
