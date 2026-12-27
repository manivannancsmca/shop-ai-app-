import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { useSalesReport } from "./adminHooks.js";
import { ColumnChart } from "./ColumnChart.jsx";
import { Growth } from "./dashboard/Growth.jsx";
import { findTicks, groupDays } from "./dashboard/reportMath.js";
import { RevenueChart } from "./dashboard/RevenueChart.jsx";
import { formatDay, formatDays } from "./dashboard/texts.js";
import { listStatusBars } from "./orderCharts.js";

const MAX_PRODUCTS = 5;
const MANY_DAYS = 62; // then a column is a week, because hundreds of columns are too thin

/**
 * Four small charts above the order list. They count all orders of these days, also if the list shows only one status.
 * A click on a status or on a product filters the list.
 * @param {{days: {from: string, to: string}, status: string, text: string, onStatus: (status: string) => void,
 *   onProduct: (name: string) => void}} props days: from chooseChartDays. status and text: what the list shows now
 */
export function OrderCharts({ days, status, text, onStatus, onProduct }) {
  const { data: report, error, isPlaceholderData } = useSalesReport(days);
  const key = report && report.from + report.to; // a new key makes new charts, so they grow again for other days

  return (
    <section className="order-charts" aria-label="Charts" aria-busy={isPlaceholderData || (!report && !error)}>
      <ErrorMessage error={error} />
      {!error && (
        <div className="order-chart-row">
          {report ? (
            <>
              <OrdersCard key={`orders ${key}`} report={report} />
              <StatusCard key={`status ${key}`} statuses={report.statuses} chosen={status} onChoose={onStatus} />
              <MoneyCard key={`money ${key}`} report={report} />
              <ProductCard key={`products ${key}`} sellers={report.bestSellers} chosen={text} onChoose={onProduct} />
            </>
          ) : (
            [1, 2, 3, 4].map((number) => <div key={number} className="card bone" />) // so the list does not jump
          )}
        </div>
      )}
    </section>
  );
}

function ChartCard({ title, children }) {
  return (
    <section className="card">
      <h2>{title}</h2>
      {children}
    </section>
  );
}

function OrdersCard({ report }) {
  const groups = groupInCharts(report.days);
  const values = groups.map((group) => group.orders);
  const highest = Math.max(...values);
  // There is no half order. And without the lines far above the highest column, the columns are higher
  const ticks = findTicks(highest).filter((tick, index, all) => Number.isInteger(tick) && (index < 2 || all[index - 1] < highest));
  const best = values.indexOf(highest);

  const columns = groups.map((group, index) => ({
    key: group.from,
    value: group.orders,
    day: formatDay(group.from, false),
    mark: index === best && highest > 0 ? formatNumber(highest) : undefined,
    tip: (
      <>
        {formatDays(group.from, group.to)}
        <strong>{countOrders(group.orders)}</strong>
        {formatNumber(group.purchases)} paid
      </>
    ),
  }));

  return (
    <ChartCard title="Orders">
      <Total text={formatNumber(report.totals.orders)} now={report.totals.orders} before={report.previous.orders} />
      {highest === 0 ? <NoOrders /> : (
        <ColumnChart label="Chart of the orders" columns={columns} ticks={ticks} formatTick={formatNumber} />
      )}
    </ChartCard>
  );
}

function StatusCard({ statuses, chosen, onChoose }) {
  const bars = listStatusBars(statuses);
  return (
    <ChartCard title="Order status">
      {bars.length === 0 && <NoOrders />}
      <ul className="chart-bars status-bars">
        {bars.map(({ status, title, count, color, width }) => (
          <Bar key={status} title={title} count={count} color={color} width={width} isChosen={status === chosen}
            hint={`${title}: ${countOrders(count)}`} onClick={() => onChoose(status === chosen ? "" : status)} />
        ))}
      </ul>
    </ChartCard>
  );
}

function MoneyCard({ report }) {
  const { totals, previous } = report;
  return (
    <ChartCard title="Money from paid orders">
      <Total text={formatPrice(totals.revenue)} now={totals.revenue} before={previous.revenue} />
      {totals.revenue === 0 ? <p className="quiet">No order is paid in this time.</p> : (
        <RevenueChart groups={groupInCharts(report.days)} height={125} />
      )}
    </ChartCard>
  );
}

function ProductCard({ sellers, chosen, onChoose }) {
  const shown = sellers.slice(0, MAX_PRODUCTS);
  return (
    <ChartCard title="Most sold products">
      {shown.length === 0 && <p className="quiet">No order is paid in this time.</p>}
      <ul className="chart-bars">
        {shown.map(({ productId, name, quantity }) => (
          <Bar key={productId} title={name} count={quantity} width={(quantity / shown[0].quantity) * 100} isChosen={name === chosen}
            hint={`${name}: ${formatNumber(quantity)} sold`} onClick={() => onChoose(name === chosen ? "" : name)} />
        ))}
      </ul>
    </ChartCard>
  );
}

/** One line with a name, a number and a bar. A click filters the list, and a second click removes the filter. */
function Bar({ title, count, color, width, isChosen, hint, onClick }) {
  return (
    <li>
      <button type="button" aria-pressed={isChosen} title={hint} onClick={onClick}>
        <span className="chart-bar-title">{title}</span>
        <strong>{formatNumber(count)}</strong>
        <span className="bar-line">
          <span style={{ width: `${width}%`, background: color }} />
        </span>
      </button>
    </li>
  );
}

function Total({ text, now, before }) {
  return (
    <p className="chart-total">
      <strong>{text}</strong>
      <Growth now={now} before={before} />
    </p>
  );
}

function NoOrders() {
  return <p className="quiet">There are no orders in this time.</p>;
}

function groupInCharts(days) {
  return groupDays(days, days.length > MANY_DAYS ? "WEEK" : "DAY");
}

function countOrders(count) {
  return `${formatNumber(count)} ${count === 1 ? "order" : "orders"}`;
}
