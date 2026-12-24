import { useNavigate, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { STATUS_TITLES } from "../orders/statusTexts.js";
import { useAdminList } from "./adminHooks.js";
import { OrderTable } from "./OrderTable.jsx";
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
      {data?.total > 0 && <OrderTable orders={data.orders} />}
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
