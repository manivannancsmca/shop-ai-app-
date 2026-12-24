import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { useAdminList } from "./adminHooks.js";

/** The work that waits for the admin. */
export function OverviewPage() {
  return (
    <>
      <title>Overview | Kadai admin</title>
      <h1>Needs you now</h1>
      <ul className="tiles">
        <Tile path="/api/admin/orders" filter="status=CONFIRMED" link="/admin/orders" text="Orders to pack" />
        <Tile path="/api/admin/orders" filter="status=SHIPPED" link="/admin/orders" text="Orders on their way" />
        <Tile path="/api/admin/orders" filter="status=REFUND_PENDING" link="/admin/orders" text="Refunds not finished" />
        <Tile path="/api/admin/payments" filter="status=UNKNOWN" link="/admin/payments" text="Payments without an answer" />
        <Tile path="/api/admin/returns" filter="status=REQUESTED" link="/admin/returns" text="Returns to decide" />
        <Tile path="/api/admin/returns" filter="status=ACCEPTED" link="/admin/returns" text="Returns on their way back" />
        <Tile path="/api/admin/stock" filter="low=true" link="/admin/stock" text="Products low or out of stock" />
        <Tile path="/api/admin/products" filter="status=DRAFT" link="/admin/products" text="Products not published yet" />
      </ul>
    </>
  );
}

/** We need only the number, so we ask for a very short list. */
function Tile({ path, filter, link, text }) {
  const { data, error } = useAdminList(path, `${filter}&size=1`);
  return (
    <li>
      <Link to={`${link}?${filter}`}>
        <strong>{data ? data.total : "-"}</strong> {text}
      </Link>
      <ErrorMessage error={error} />
    </li>
  );
}
