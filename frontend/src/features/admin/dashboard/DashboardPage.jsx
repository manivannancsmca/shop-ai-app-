import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatNumber, formatPrice } from "../../../shared/formatters.js";
import { Button } from "../../../shop/Button.jsx";
import { Icon } from "../../../shop/Icon.jsx";
import { Loading } from "../../../shop/Loading.jsx";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";
import { useAdminList, useSalesReport } from "../adminHooks.js";
import { OrderTable } from "../OrderTable.jsx";
import { useWaitingWork } from "../waitingWork.js";
import { BestSellers } from "./BestSellers.jsx";
import { Funnel } from "./Funnel.jsx";
import { OrdersDonut } from "./OrdersDonut.jsx";
import { readPeriod, today } from "./period.js";
import { PeriodPicker } from "./PeriodPicker.jsx";
import { SalesCard } from "./SalesCard.jsx";
import { SourceBars } from "./SourceBars.jsx";
import { StatCard } from "./StatCard.jsx";
import { formatDays } from "./texts.js";

/** The first page of the admin area: the work that waits, and how the shop is doing. */
export function DashboardPage() {
  const [params] = useSearchParams();
  const period = readPeriod(params, today());
  const { data: report, error, isPlaceholderData } = useSalesReport(period);
  const reportLink = `/admin/reports?${params}`; // the same days there

  return (
    <>
      <title>Dashboard | Kadai admin</title>
      <h1>Dashboard</h1>
      <NeedsYouNow />
      <div className="section-title">
        <div>
          <h2>How the shop is doing</h2>
          <p className="quiet">{formatDays(period.from, period.to)}, compared with the same number of days before</p>
        </div>
        <PeriodPicker period={period} />
      </div>
      <ErrorMessage error={error} />
      {!report && !error && <Loading />}
      {report && (
        // aria-busy: the new numbers are loading. admin.css makes the old ones paler
        <div className="dashboard" aria-busy={isPlaceholderData}>
          <Stats report={report} />
          <SalesCard report={report} />
          <OrdersDonut statuses={report.statuses} />
          <Funnel report={report} />
          <SourceBars sources={report.sources} />
          <BestSellers sellers={report.bestSellers.slice(0, 5)} to={reportLink} />
          <RecentOrders />
        </div>
      )}
      <div className="report-banner">
        <Icon name="chart" />
        <div>
          <h2>All numbers in one report</h2>
          <p>Sales by day, week or month, and a file for Excel.</p>
        </div>
        <Button as={Link} variant="white" to={reportLink}>
          Open sales report
        </Button>
      </div>
    </>
  );
}

function NeedsYouNow() {
  return (
    <section>
      <h2>Needs you now</h2>
      <ul className="tiles">
        {useWaitingWork().map(({ text, icon, link, total, error }) => (
          <li key={text}>
            <Link to={link} className={total > 0 ? "tile tile-open" : "tile"}>
              <Icon name={icon} />
              <strong>{total ?? "-"}</strong>
              <span>{text}</span>
            </Link>
            <ErrorMessage error={error} />
          </li>
        ))}
      </ul>
    </section>
  );
}

function Stats({ report }) {
  const { totals, previous, days } = report;
  return (
    <ul className="stat-cards">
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

function RecentOrders() {
  const { data, error } = useAdminList("/api/admin/orders", "size=5");
  return (
    <section className="card wide">
      <SectionTitle title="Newest orders" to="/admin/orders" linkText="View all" />
      <ErrorMessage error={error} />
      {data?.total === 0 && <p className="quiet">There are no orders yet.</p>}
      {data?.total > 0 && <OrderTable orders={data.orders} />}
    </section>
  );
}
