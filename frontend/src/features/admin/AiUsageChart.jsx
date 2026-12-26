import { useState } from "react";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { ColumnChart } from "./ColumnChart.jsx";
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

/** One column for each day. */
export function AiUsageChart({ days }) {
  const [shown, setShown] = useState("answers");
  const values = days.map(VALUES[shown]);

  const columns = days.map((day, index) => ({
    key: day.name,
    value: values[index],
    day: formatDay(day.name, false),
    tip: (
      <>
        {formatDay(day.name)}
        <strong>{formatNumber(day.answers)} {day.answers === 1 ? "answer" : "answers"}</strong>
        {formatNumber(day.inputTokens + day.outputTokens)} tokens, {formatPrice(day.cost)}
      </>
    ),
  }));

  return (
    <section className="card ai-chart-card">
      <div className="ai-card-head">
        <h2>Usage by day</h2>
        <div className="segments">
          <ListTabs tabs={TABS} chosen={shown} onChoose={setShown} label="Numbers in the chart" />
        </div>
      </div>
      <ColumnChart label="Chart of the usage by day" columns={columns} ticks={findTicks(Math.max(...values))}
        formatTick={(tick) => (shown === "cost" ? "₹" : "") + shortNumber.format(tick)} />
    </section>
  );
}
