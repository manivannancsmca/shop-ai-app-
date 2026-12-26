import { useState } from "react";
import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { Button } from "../../shop/Button.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useSalesReport } from "./adminHooks.js";
import { BestSellers } from "./dashboard/BestSellers.jsx";
import { Funnel } from "./dashboard/Funnel.jsx";
import { OrderRing } from "./dashboard/OrderRing.jsx";
import { readPeriod, today } from "./dashboard/period.js";
import { PeriodPicker } from "./dashboard/PeriodPicker.jsx";
import { groupDays, toCsv } from "./dashboard/reportMath.js";
import { SalesChart } from "./dashboard/SalesChart.jsx";
import { SourceBars } from "./dashboard/SourceBars.jsx";
import { StepPicker } from "./dashboard/StepPicker.jsx";
import { formatDays } from "./dashboard/texts.js";
import { downloadCsv } from "./downloadCsv.js";

/** All numbers of the dashboard as charts and tables, and a file for Excel. On a big screen only the tables scroll. */
export function AdminReportPage() {
  const [params] = useSearchParams();
  const period = readPeriod(params, today());
  const { data: report, error, isPlaceholderData } = useSalesReport(period);
  const days = report && report.from + report.to; // a new key makes a new chart, so it grows again for other days

  return (
    <div className="report-page">
      <title>Sales report | Kadai admin</title>
      <div className="ai-head dash-head">
        <div>
          <h1>Sales report</h1>
          <p className="quiet ai-note">{formatDays(period.from, period.to)}</p>
        </div>
        <PeriodPicker period={period} />
        <HowWeCount />
      </div>
      <ErrorMessage error={error} />
      {!report && !error && <Loading shape="report" />}
      {report && (
        <div className="report" aria-busy={isPlaceholderData}>
          <Sales report={report} />
          <BestSellers key={`sellers ${days}`} sellers={report.bestSellers} />
          <OrderRing key={`orders ${days}`} statuses={report.statuses} />
          <Funnel key={`funnel ${days}`} report={report} />
          <SourceBars key={`sources ${days}`} sources={report.sources} />
        </div>
      )}
    </div>
  );
}

/** The chart and the table show the same numbers. */
function Sales({ report }) {
  const [step, setStep] = useState("DAY");
  const groups = groupDays(report.days, step);

  function download() {
    downloadCsv(`sales-${report.from}-to-${report.to}.csv`, toCsv(groups));
  }

  return (
    <section className="card report-sales">
      <div className="ai-card-head">
        <h2>Sales</h2>
        <StepPicker step={step} onChange={setStep} />
        <Button variant="white" size="small" icon="download" onClick={download}>
          Download for Excel
        </Button>
      </div>
      <div className="sales-view">
        {report.totals.orders === 0 && <p className="quiet sales-chart">There are no orders in this time.</p>}
        {report.totals.orders > 0 && <SalesChart report={report} groups={groups} step={step} />}
        <SalesTable key={step} groups={groups} totals={report.totals} />
      </div>
    </section>
  );
}

function SalesTable({ groups, totals }) {
  return (
    <div className="scroll-table" tabIndex={0} role="group" aria-label="Sales">
      <table>
        <thead>
          <tr>
            <th>Days</th>
            <th className="number">Orders</th>
            <th className="number">Paid orders</th>
            <th className="number">Revenue</th>
          </tr>
        </thead>
        <tbody>
          {/* The newest days first */}
          {groups.toReversed().map((group) => (
            <tr key={group.from}>
              <td className="days">{formatDays(group.from, group.to)}</td>
              <td className="number">{formatNumber(group.orders)}</td>
              <td className="number">{formatNumber(group.purchases)}</td>
              <td className="number">{formatPrice(group.revenue)}</td>
            </tr>
          ))}
        </tbody>
        <tfoot>
          <tr>
            <th>Total</th>
            <td className="number">{formatNumber(totals.orders)}</td>
            <td className="number">{formatNumber(totals.purchases)}</td>
            <td className="number">{formatPrice(totals.revenue)}</td>
          </tr>
        </tfoot>
      </table>
    </div>
  );
}

/** A button that opens a small window. "popover" is a part of HTML, see AdminLayout. */
function HowWeCount() {
  return (
    <>
      <Button type="button" variant="white" size="small" icon="question" popoverTarget="how-we-count">
        How we count
      </Button>
      <div id="how-we-count" className="bar-menu" popover="auto">
        <h2>How we count</h2>
        <ul className="plain-list">
          <li>Orders are all orders, also the ones that were cancelled or not paid.</li>
          <li>Revenue counts only paid orders. A cancelled order does not count. A returned product is not subtracted.</li>
          <li>The revenue of a product is its price before a coupon.</li>
          <li>We count a visitor once for each browser tab, without any personal data. So these numbers are not exact.</li>
        </ul>
      </div>
    </>
  );
}
