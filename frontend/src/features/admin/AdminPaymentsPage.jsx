import { Link } from "react-router";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { usePayments } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { TableHead } from "./TableHead.jsx";
import { PaymentFileButton } from "./PaymentFileButton.jsx";
import { PaymentSums } from "./PaymentSums.jsx";
import { isRefundOpen, PAYMENT_TITLES, PAYMENT_TONES } from "./paymentTexts.js";
import { useWaitingTabs } from "./waitingTabs.js";

const TABS = [["", "All"], ...Object.entries(PAYMENT_TITLES)];

const COLUMNS = [
  { title: "Order", sort: "orderId", kind: "number" },
  { title: "Customer" },
  { title: "Payment page opened", sort: "startedAt", kind: "date" },
  { title: "Amount", sort: "amount", kind: "number", className: "number" },
  { title: "Refunded", className: "number" },
  { title: "Status", sort: "status", kind: "group" },
];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminPaymentsPage() {
  const address = useListAddress();
  const { params, text, status, page, size } = address;
  const customerId = params.get("customerId");
  const tabs = useWaitingTabs(TABS, (tab) => `/admin/payments?status=${tab}`);
  const filter = { text, status, customerId, page, size, options: address.options };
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
        <PaymentFileButton />
      </div>
      <ListBox name="Payments" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={tabs}
        onlyCustomer={customerId && <Link to={`/admin/customers/${customerId}`}>Only one customer</Link>}
        days="Opened" columns={COLUMNS}
        list={data} placeholder="Order, reference, name or email" note={findNote(data)}
        emptyText="There are no payments here.">
        <PaymentSums filter={filter} isRefundOpen={data?.payments.some(isRefundOpen) ?? false} />
        <PaymentRows address={address} payments={data?.payments} customers={data?.customers} isOld={isPlaceholderData} />
      </ListBox>
    </div>
  );
}

/** How the search worked, if it was not the usual way. */
function findNote(data) {
  if (data?.similar) {
    return "Nothing has exactly these words. These customers have a similar name or email.";
  }
  if (data?.simple) {
    return "The full search is not ready. For now, only an order number or the start of a reference works.";
  }
  return undefined;
}

function PaymentRows({ address, payments, customers, isOld }) {
  // Without a name: the account was deleted, or the full search is not ready
  const customerOf = (payment) => customers.find((customer) => customer.id === payment.customerId);
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list payment-list" tabIndex={0} role="group" aria-label="Payments" aria-busy={isOld}>
      <table>
        <TableHead columns={COLUMNS} address={address} />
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
