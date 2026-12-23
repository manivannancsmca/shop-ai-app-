import { Link, useNavigate, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { STATUS_TITLES } from "../orders/statusTexts.js";
import { useAdminList } from "./adminHooks.js";
import { PageButtons } from "./PageButtons.jsx";

export function AdminOrdersPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/orders", params);

  function chooseStatus(event) {
    setParams(event.target.value ? { status: event.target.value } : {});
  }

  return (
    <>
      <title>Orders | Kadai admin</title>
      <h1>Orders</h1>
      <div className="admin-filters">
        <Field as="select" label="Status" value={params.get("status") ?? ""} onChange={chooseStatus} required={false}>
          <option value="">All</option>
          {Object.entries(STATUS_TITLES).map(([status, title]) => (
            <option key={status} value={status}>
              {title}
            </option>
          ))}
        </Field>
        <OpenOrderForm />
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no orders here.</p>}
      {data?.total > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Order</th>
                <th>Placed</th>
                <th className="number">Total</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {data.orders.map((order) => (
                <tr key={order.id}>
                  <td>
                    <Link to={`/admin/orders/${order.id}`}>{order.orderNumber}</Link>
                    <p className="quiet">{order.address.fullName}</p>
                  </td>
                  <td>{formatDateTime(order.placedAt)}</td>
                  <td className="number">{formatPrice(order.total, order.currency)}</td>
                  <td>{STATUS_TITLES[order.status]}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <PageButtons list={data} />}
    </>
  );
}

/** The order number is "KD-" and the id, so we can open the order directly. */
function OpenOrderForm() {
  const navigate = useNavigate();

  function open(event) {
    event.preventDefault();
    const orderNumber = new FormData(event.target).get("orderNumber");
    navigate(`/admin/orders/${orderNumber.trim().toUpperCase().replace("KD-", "")}`);
  }

  return (
    <form onSubmit={open}>
      <Field label="Order number" name="orderNumber" placeholder="KD-12" pattern="\s*([Kk][Dd]-)?[0-9]+\s*"
        title="For example KD-12" />
      <button className="button button-white">Open</button>
    </form>
  );
}
