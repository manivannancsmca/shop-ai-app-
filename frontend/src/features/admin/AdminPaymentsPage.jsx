import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { isRefundOpen, PAYMENT_TITLES, PAYMENT_TONES } from "./paymentTexts.js";

const TABS = [["", "All"], ...Object.entries(PAYMENT_TITLES)];

export function AdminPaymentsPage() {
  const { params, text, status, page, size, change, clear } = useListAddress();
  const customerId = params.get("customerId");
  const filter = new URLSearchParams({ q: text, page, size });
  if (status) filter.set("status", status);
  if (customerId) filter.set("customerId", customerId);
  // A refund takes a few seconds, so we ask again until it is done
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/payments", filter, (list) =>
    list.payments.some(isRefundOpen),
  );

  return (
    <>
      <title>Payments | Kadai admin</title>
      <h1>Payments</h1>
      <p className="quiet">To send money back, cancel the order or receive the return. The refund then starts by itself.</p>
      {customerId && (
        <p>
          Only of <Link to={`/admin/customers/${customerId}`}>one customer</Link>.{" "}
          <Link to="/admin/payments">Show all</Link>
        </p>
      )}
      <section className="card list-box">
        <div className="list-tools">
          <ListSearch name="Payments" placeholder="Order number or payment reference" text={text}
            onSearch={(q) => change({ q }, { replace: true })} />
          <ListTabs tabs={TABS} chosen={status} onChoose={(tab) => change({ status: tab })} />
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total} payments found`}
        </p>
        {data?.payments.length > 0 && <PaymentRows payments={data.payments} isOld={isPlaceholderData} />}
        {data?.payments.length === 0 && !isPlaceholderData && (
          <div className="list-message">
            <p>{text ? `We found no payments for "${text}".` : "There are no payments here."}</p>
            {(text || status || customerId || params.has("page")) && (
              <button className="button button-white" onClick={clear}>
                Show all payments
              </button>
            )}
          </div>
        )}
        {data?.payments.length > 0 && (
          <PageNumbers list={data} onPage={(number) => change({ page: number })}
            onSize={(rows) => change({ size: rows })} />
        )}
      </section>
    </>
  );
}

function PaymentRows({ payments, isOld }) {
  return (
    <div className="table-box row-list payment-list" aria-busy={isOld}>
      <table>
        <thead>
          <tr>
            <th>Order</th>
            <th>Customer</th>
            <th>Payment page opened</th>
            <th className="number">Amount</th>
            <th className="number">Refunded</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {payments.map((payment) => (
            <tr key={payment.id}>
              <td>
                <Link to={`/admin/orders/${payment.orderId}`}>KD-{payment.orderId}</Link>
                <p className="quiet">{payment.reference}</p>
              </td>
              <td>
                <Link to={`/admin/customers/${payment.customerId}`} aria-label={`Customer of KD-${payment.orderId}`}>
                  Customer
                </Link>
              </td>
              <td>{payment.startedAt ? formatDateTime(payment.startedAt) : "Not opened"}</td>
              <td className="number">{formatPrice(payment.amount, payment.currency)}</td>
              <td className="number">{payment.refunded > 0 && formatPrice(payment.refunded, payment.currency)}</td>
              <td>
                <Badge tone={PAYMENT_TONES[payment.status]}>{PAYMENT_TITLES[payment.status]}</Badge>
                {payment.refunds.some((refund) => refund.status === "PENDING") && (
                  <p className="quiet">Refund of a return started</p>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
