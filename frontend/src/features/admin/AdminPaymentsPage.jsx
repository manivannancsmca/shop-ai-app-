import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { PageButtons } from "./PageButtons.jsx";
import { isRefundOpen, PAYMENT_TITLES, PAYMENT_TONES } from "./paymentTexts.js";

export function AdminPaymentsPage() {
  const [params, setParams] = useSearchParams();
  // A refund takes a few seconds, so we ask again until it is done
  const { data, error } = useAdminList("/api/admin/payments", params, (list) => list.payments.some(isRefundOpen));
  const customerId = params.get("customerId");

  function chooseStatus(event) {
    const next = new URLSearchParams();
    if (customerId) next.set("customerId", customerId);
    if (event.target.value) next.set("status", event.target.value);
    setParams(next);
  }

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
      <div className="admin-filters">
        <Field as="select" label="Status" value={params.get("status") ?? ""} onChange={chooseStatus} required={false}>
          <option value="">All</option>
          {Object.entries(PAYMENT_TITLES).map(([status, title]) => (
            <option key={status} value={status}>
              {title}
            </option>
          ))}
        </Field>
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no payments here.</p>}
      {data?.payments.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Order</th>
                <th>Payment page opened</th>
                <th className="number">Amount</th>
                <th className="number">Refunded</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {data.payments.map((payment) => (
                <PaymentRow key={payment.id} payment={payment} />
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <PageButtons list={data} />}
    </>
  );
}

function PaymentRow({ payment }) {
  const openRefunds = payment.refunds.filter((refund) => refund.status === "PENDING").length;
  return (
    <tr>
      <td>
        <Link to={`/admin/orders/${payment.orderId}`}>KD-{payment.orderId}</Link>{" "}
        <Link to={`/admin/customers/${payment.customerId}`} aria-label={`Customer of KD-${payment.orderId}`}>
          Customer
        </Link>
        <p className="quiet">Reference {payment.reference}</p>
      </td>
      <td>{payment.startedAt ? formatDateTime(payment.startedAt) : "-"}</td>
      <td className="number">{formatPrice(payment.amount, payment.currency)}</td>
      <td className="number">{payment.refunded > 0 ? formatPrice(payment.refunded, payment.currency) : "-"}</td>
      <td>
        <Badge tone={PAYMENT_TONES[payment.status]}>{PAYMENT_TITLES[payment.status]}</Badge>
        {openRefunds > 0 && <p className="quiet">Refund of a return started</p>}
      </td>
    </tr>
  );
}
