import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatNumber, formatPrice } from "../../../shared/formatters.js";
import { Button } from "../../../shop/Button.jsx";
import { Loading } from "../../../shop/Loading.jsx";
import { useSalesReport } from "../adminHooks.js";
import { Details } from "./Details.jsx";
import { OrderStatuses } from "./OrderStatuses.jsx";
import { readPeriod, today } from "./period.js";
import { PeriodPicker } from "./PeriodPicker.jsx";
import { SalesCard } from "./SalesCard.jsx";
import { StatCard } from "./StatCard.jsx";
import { formatDays } from "./texts.js";
import { WaitingWork } from "./WaitingWork.jsx";

/** The first page of the admin area: how the shop is doing, and the work that waits. */
export function DashboardPage() {
  const [params] = useSearchParams();
  const period = readPeriod(params, today());
  const { data: report, error, isPlaceholderData } = useSalesReport(period);
  const reportLink = `/admin/reports?${params}`; // the same days there

  return (
    <>
      <title>Dashboard | Kadai admin</title>
      <div className="ai-head dash-head">
        <div>
          <h1>Dashboard</h1>
          <p className="quiet ai-note">
            {formatDays(period.from, period.to)}, compared with the same number of days before
          </p>
        </div>
        <PeriodPicker period={period} />
        <Button as={Link} variant="white" size="small" icon="chart" to={reportLink}>
          Sales report
        </Button>
      </div>
      <ErrorMessage error={error} />
      <div className="ai-layout dash">
        {/* aria-busy: the new numbers are loading. admin.css makes the old ones paler */}
        <div className="ai-usage" aria-busy={isPlaceholderData}>
          {!report && !error && <Loading shape="report" />}
          {report && (
            <>
              <Stats report={report} />
              <SalesCard report={report} />
              <Details report={report} reportLink={reportLink} />
            </>
          )}
        </div>
        <div className="dash-side">
          <WaitingWork />
          {report && <OrderStatuses statuses={report.statuses} />}
        </div>
      </div>
    </>
  );
}

function Stats({ report }) {
  const { totals, previous, days } = report;
  return (
    <ul className="ai-stats">
      <StatCard title="Revenue" icon="rupee" text={formatPrice(totals.revenue)}
        now={totals.revenue} before={previous.revenue} values={days.map((day) => day.revenue)} />
      <StatCard title="Orders" icon="cart" text={formatNumber(totals.orders)}
        now={totals.orders} before={previous.orders} values={days.map((day) => day.orders)} />
      <StatCard title="Customers" icon="people" text={formatNumber(totals.customers)}
        now={totals.customers} before={previous.customers} values={days.map((day) => day.customers)} />
      <StatCard title="Average order" icon="box" text={formatPrice(totals.averageOrder)}
        now={totals.averageOrder} before={previous.averageOrder}
        values={days.map((day) => (day.purchases === 0 ? 0 : day.revenue / day.purchases))} />
    </ul>
  );
}
