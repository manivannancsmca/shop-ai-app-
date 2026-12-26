import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { usePayments } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { PaymentFileButton } from "./PaymentFileButton.jsx";
import { PaymentSums } from "./PaymentSums.jsx";
import { isRefundOpen, PAYMENT_TITLES, PAYMENT_TONES } from "./paymentTexts.js";
import { useWaitingTabs } from "./waitingTabs.jsx";

const TABS = [["", "All"], ...Object.entries(PAYMENT_TITLES)];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminPaymentsPage() {
  const { params, text, status, page, size, change, clear } = useListAddress();
  const customerId = params.get("customerId");
  const tabs = useWaitingTabs(TABS, (tab) => `/admin/payments?status=${tab}`);
  const filter = { text, status, customerId, page, size };
  // A refund takes a few seconds, so we ask again until it is done
  const { data, error, isPlaceholderData } = usePayments(filter, (list) => list.payments.some(isRefundOpen));

  return (
    <div className="list-page">
      <title>Payments | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Payments</h1>
          <p className="quiet ai-note">
            To send money back, cancel the order or receive the return. The refund then starts by itself.
          </p>
        </div>
        <ListSearch name="Payments" placeholder="Order, reference, name or email" text={text}
          onSearch={(q) => change({ q }, { replace: true })} />
        <PaymentFileButton />
      </div>
      {customerId && (
        <p>
          Only of <Link to={`/admin/customers/${customerId}`}>one customer</Link>.{" "}
          <Link to="/admin/payments">Show all</Link>
        </p>
      )}
      <section className="card list-box">
        <div className="list-tools only-tabs">
          <ListTabs tabs={tabs} chosen={status} onChoose={(tab) => change({ status: tab })} />
        </div>
        <PaymentSums filter={filter} isRefundOpen={data?.payments.some(isRefundOpen) ?? false} />
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total} payments found`}
        </p>
        {data?.similar && (
          <p className="search-note">Nothing has exactly these words. These customers have a similar name or email.</p>
        )}
        {data?.simple && (
          <p className="search-note">
            The full search is not ready. For now, only an order number or the start of a reference works.
          </p>
        )}
        {data?.payments.length > 0 && (
          <PaymentRows key={params.toString()} payments={data.payments} customers={data.customers}
            isOld={isPlaceholderData} />
        )}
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
    </div>
  );
}

function PaymentRows({ payments, customers, isOld }) {
  // Without a name: the account was deleted, or the full search is not ready
  const customerOf = (payment) => customers.find((customer) => customer.id === payment.customerId);
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list payment-list" tabIndex={0} role="group" aria-label="Payments" aria-busy={isOld}>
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
            // The link covers the row, so only a title on the row can show a reference that is cut
            <tr key={payment.id} title={payment.reference}>
              <td>
                <Link to={`/admin/orders/${payment.orderId}`}>KD-{payment.orderId}</Link>
                <p className="quiet">{payment.reference}</p>
              </td>
              <td>
                <Link to={`/admin/customers/${payment.customerId}`} aria-label={`Customer of KD-${payment.orderId}`}>
                  {customerOf(payment)?.fullName ?? "Customer"}
                </Link>
                {customerOf(payment) && <p className="quiet">{customerOf(payment).email}</p>}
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
