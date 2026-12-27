import { Link } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatDateTime, formatNumber, formatPrice } from "../../../shared/formatters.js";
import { Icon } from "../../../shop/Icon.jsx";
import { Loading } from "../../../shop/Loading.jsx";
import { StatusBadge } from "../../orders/StatusBadge.jsx";
import { useAdminList, useAdminOrder, useAiSettings, useSalesReport } from "../adminHooks.js";
import { addUsage } from "../aiUsage.js";
import { SellerTable } from "../dashboard/BestSellers.jsx";
import { FunnelSteps } from "../dashboard/Funnel.jsx";
import { Growth } from "../dashboard/Growth.jsx";
import { today } from "../dashboard/period.js";
import { SourceList } from "../dashboard/SourceBars.jsx";
import { useWaitingWork } from "../waitingWork.js";
import { countText, daysText, readDays } from "./askTexts.js";

const PAID_ORDERS = ["paid order", "paid orders"];

/** Three answers need the same report. children is a function that gets it, and the text for the days. */
function ReportAnswer({ understood, children }) {
  const days = readDays(understood, today());
  const { data: report, error } = useSalesReport(days);
  if (error) return <ErrorMessage error={error} />;
  if (!report) return <Loading />;
  return (
    <>
      {children(report, daysText(days, today()))}
      <p className="ask-links">
        <Link to={`/admin/reports?${new URLSearchParams({ period: "OWN", ...days })}`}>Open the sales report</Link>
      </p>
    </>
  );
}

export function SalesAnswer(understood) {
  return (
    <ReportAnswer understood={understood}>
      {({ totals, previous }, days) => (
        <>
          <p className="chat-answer">
            The revenue was <strong>{formatPrice(totals.revenue)}</strong> {days}.{" "}
            {countText(totals.purchases, PAID_ORDERS)}
          </p>
          <dl className="ask-numbers">
            <NumberBox title="Revenue" text={formatPrice(totals.revenue)} now={totals.revenue} before={previous.revenue} />
            <NumberBox title="All orders" text={formatNumber(totals.orders)} now={totals.orders} before={previous.orders} />
            <NumberBox title="Average order" text={formatPrice(totals.averageOrder)} now={totals.averageOrder}
              before={previous.averageOrder} />
            <NumberBox title="New customers" text={formatNumber(totals.newCustomers)} now={totals.newCustomers}
              before={previous.newCustomers} />
          </dl>
          <p className="quiet">The arrows compare with the same number of days before.</p>
        </>
      )}
    </ReportAnswer>
  );
}

function NumberBox({ title, text, now, before }) {
  return (
    <div>
      <dt>{title}</dt>
      <dd>
        <strong>{text}</strong>
        {before !== undefined && <Growth now={now} before={before} />}
      </dd>
    </div>
  );
}

export function BestSellerAnswer(understood) {
  return (
    <ReportAnswer understood={understood}>
      {({ bestSellers }, days) => (
        <>
          <p className="chat-answer">
            {bestSellers.length > 0 ? `${bestSellers[0].name} was sold most often ${days}.` : `Nothing was sold ${days}.`}
          </p>
          {bestSellers.length > 0 && (
            <div className="ask-box">
              <SellerTable sellers={bestSellers.slice(0, 10)} />
            </div>
          )}
        </>
      )}
    </ReportAnswer>
  );
}

export function VisitorAnswer(understood) {
  return (
    <ReportAnswer understood={understood}>
      {(report, days) => (
        <>
          <p className="chat-answer">{countText(report.totals.visits, ["visit", "visits"], days)}</p>
          <div className="ask-box">
            <FunnelSteps report={report} />
          </div>
          <div className="ask-box">
            <SourceList sources={report.sources} />
          </div>
        </>
      )}
    </ReportAnswer>
  );
}

/** The same work as on the dashboard, but only the lines with work. */
export function TodoAnswer() {
  const work = useWaitingWork();
  const open = work.filter(({ total }) => total > 0);
  const broken = work.find(({ error }) => error);
  if (open.length === 0 && !broken && work.some(({ total }) => total === undefined)) {
    return <Loading />;
  }
  return (
    <>
      <p className="chat-answer">
        {open.length > 0 ? "This work waits for you:" : broken ? "I cannot read all lists now." : "Nothing waits for you. Well done!"}
      </p>
      {broken && <ErrorMessage error={broken.error} />}
      {open.length > 0 && (
        <ul className="ask-rows work-list">
          {open.map(({ text, icon, link, total }) => (
            <li key={text}>
              <Link to={link} className="work work-open">
                <Icon name={icon} />
                <span>{text}</span>
                <strong>{formatNumber(total)}</strong>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

/** One order. "word" is its number without "KD-". */
export function OneOrderAnswer({ word }) {
  const { data: order, error } = useAdminOrder(word);
  if (error?.status === 404) return <p className="chat-answer">There is no order KD-{word}.</p>;
  if (error) return <ErrorMessage error={error} />;
  if (!order) return <Loading />;
  return (
    <>
      <p className="chat-answer">
        {order.orderNumber} is from {order.address.fullName} in {order.address.city}, from {formatDateTime(order.placedAt)}.{" "}
        <StatusBadge status={order.status} />
      </p>
      <ul className="ask-rows found-list">
        {order.items.map((item) => (
          <li key={item.productId}>
            <div>{item.quantity} × {item.productName}</div>
          </li>
        ))}
        <li>
          <div>Total</div>
          <strong>{formatPrice(order.total, order.currency)}</strong>
        </li>
      </ul>
      <p className="ask-links">
        <Link to={`/admin/orders/${order.id}`}>Open the order</Link>
      </p>
    </>
  );
}

/** How much customers use Ask Kadai in the shop. */
export function AiAnswer() {
  const { data: report, error } = useAdminList("/api/admin/ai/usage", "days=30");
  const { data: settings } = useAiSettings();
  if (error) return <ErrorMessage error={error} />;
  if (!report) return <Loading />;
  const total = addUsage(report.days);
  return (
    <>
      <p className="chat-answer">
        Ask Kadai gave customers {formatNumber(total.answers)} {total.answers === 1 ? "answer" : "answers"} with the AI in the
        last 30 days.{" "}
        {settings && (settings.assistantOn ? "It is switched on." : "It is switched off now.")}
      </p>
      <dl className="ask-numbers">
        <NumberBox title="Used today" text={`${report.usedPercent}%`} />
        <NumberBox title="Cost, 30 days" text={formatPrice(total.cost)} />
        <NumberBox title="Tokens, 30 days" text={formatNumber(total.inputTokens + total.outputTokens)} />
      </dl>
      <p className="ask-links">
        <Link to="/admin/ai">Open the AI assistant</Link>
        <Link to="/admin/ai-safety">Check the answers</Link>
      </p>
    </>
  );
}
