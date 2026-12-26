import { useState } from "react";
import { formatNumber, formatPrice } from "../../../shared/formatters.js";
import { ColumnChart } from "../ColumnChart.jsx";
import { ListTabs } from "../ListTabs.jsx";
import { Growth } from "./Growth.jsx";
import { findTicks } from "./reportMath.js";
import { formatDay, formatDays, formatMonth, formatShortPrice } from "./texts.js";

// The names are the same as in the report, see SalesReport.java
const TABS = [["revenue", "Revenue"], ["orders", "Orders"], ["purchases", "Paid orders"]];

/**
 * The same numbers as the sales table, as columns.
 * @param {{report: object, groups: object[], step: "DAY" | "WEEK" | "MONTH"}} props for the groups see groupDays
 */
export function SalesChart({ report, groups, step }) {
  const [shown, setShown] = useState("revenue");
  const isMoney = shown === "revenue";
  const values = groups.map((group) => group[shown]);
  const highest = Math.max(...values);
  const best = values.indexOf(highest); // only this column gets its number above it
  // Without the lines that are far above the highest column, the columns can be higher
  const ticks = findTicks(highest).filter((tick, index, all) => index < 2 || all[index - 1] < highest);

  const columns = groups.map((group, index) => ({
    key: group.from,
    value: values[index],
    day: step === "MONTH" ? formatMonth(group.from) : formatDay(group.from, false),
    mark: index === best && highest > 0 ? formatShort(highest) : undefined,
    tip: (
      <>
        {formatDays(group.from, group.to)}
        <strong>{formatPrice(group.revenue)}</strong>
        {formatNumber(group.orders)} {group.orders === 1 ? "order" : "orders"}, {formatNumber(group.purchases)} paid
      </>
    ),
  }));

  function formatShort(value) {
    if (isMoney) return formatShortPrice(value);
    return Number.isInteger(value) ? formatNumber(value) : ""; // there is no half order
  }

  return (
    <div className="sales-chart">
      <div className="segments">
        <ListTabs tabs={TABS} chosen={shown} onChoose={setShown} label="Numbers in the chart" />
      </div>
      <p className="chart-total">
        <strong>{isMoney ? formatPrice(report.totals.revenue) : formatNumber(report.totals[shown])}</strong>
        <Growth now={report.totals[shown]} before={report.previous[shown]} />
        <span className="quiet">compared with the days before</span>
      </p>
      {/* A new key makes new columns, so they grow again */}
      <ColumnChart key={report.from + report.to + step} label="Chart of the sales" columns={columns}
        ticks={ticks} formatTick={formatShort} />
    </div>
  );
}
