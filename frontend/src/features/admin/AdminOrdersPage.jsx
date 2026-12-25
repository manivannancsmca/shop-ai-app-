import { useNavigate, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { STATUS_TITLES } from "../orders/statusTexts.js";
import { useAdminList } from "./adminHooks.js";
import { OrderTable } from "./OrderTable.jsx";
import { PageButtons } from "./PageButtons.jsx";

const STUCK = "STUCK"; // not a status: the order waits too long for another service

export function AdminOrdersPage() {
  const [params, setParams] = useSearchParams();
  const isStuck = params.has("stuck");
  const { data, error } = useAdminList(isStuck ? "/api/admin/orders/stuck" : "/api/admin/orders", params);

  function chooseStatus(event) {
    const status = event.target.value;
    if (status === STUCK) {
      setParams({ stuck: "true" });
    } else {
      setParams(status ? { status } : {});
    }
  }

  return (
    <>
      <title>Orders | Kadai admin</title>
      <h1>Orders</h1>
      <div className="admin-filters">
        <Field as="select" label="Status" value={isStuck ? STUCK : (params.get("status") ?? "")} onChange={chooseStatus} required={false}>
          <option value="">All</option>
          <option value={STUCK}>Stuck</option>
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
