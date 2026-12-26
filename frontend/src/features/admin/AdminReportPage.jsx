import { useState } from "react";
import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { Button } from "../../shop/Button.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useSalesReport } from "./adminHooks.js";
import { BestSellers } from "./dashboard/BestSellers.jsx";
import { Funnel } from "./dashboard/Funnel.jsx";
import { readPeriod, today } from "./dashboard/period.js";
import { PeriodPicker } from "./dashboard/PeriodPicker.jsx";
import { groupDays, toCsv } from "./dashboard/reportMath.js";
import { SourceBars } from "./dashboard/SourceBars.jsx";
import { StepPicker } from "./dashboard/StepPicker.jsx";
import { formatDays } from "./dashboard/texts.js";

/** All numbers of the dashboard as tables, and a file for Excel. On a big screen only the tables scroll. */
export function AdminReportPage() {
  const [params] = useSearchParams();
  const period = readPeriod(params, today());
  const { data: report, error, isPlaceholderData } = useSalesReport(period);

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
      {!report && !error && <Loading />}
      {report && (
        <div className="report" aria-busy={isPlaceholderData}>
          <SalesTable report={report} />
          <BestSellers sellers={report.bestSellers} />
          <Funnel report={report} />
          <SourceBars sources={report.sources} />
        </div>
      )}
    </div>
  );
}

function SalesTable({ report }) {
  const [step, setStep] = useState("DAY");
  const groups = groupDays(report.days, step);

  function download() {
    // \uFEFF tells Excel that the text is UTF-8
    const address = URL.createObjectURL(new Blob(["\uFEFF", toCsv(groups)], { type: "text/csv" }));
    const link = document.createElement("a");
    link.href = address;
    link.download = `sales-${report.from}-to-${report.to}.csv`;
    link.click();
    URL.revokeObjectURL(address);
  }

  return (
    <section className="card">
      <div className="ai-card-head">
        <h2>Sales</h2>
        <StepPicker step={step} onChange={setStep} />
        <Button variant="white" size="small" icon="download" onClick={download}>
          Download for Excel
        </Button>
      </div>
      <div className="scroll-table" key={step} tabIndex={0} role="group" aria-label="Sales">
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
              <td className="number">{formatNumber(report.totals.orders)}</td>
              <td className="number">{formatNumber(report.totals.purchases)}</td>
              <td className="number">{formatPrice(report.totals.revenue)}</td>
            </tr>
          </tfoot>
        </table>
      </div>
    </section>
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
