import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate, formatPrice } from "../../shared/formatters.js";
import { useOrders } from "./orderHooks.js";
import { STATUS_TITLES } from "./statusTexts.js";

export function OrdersPage() {
  const [page, setPage] = useState(0);
  const { data, error } = useOrders(page);

  return (
    <>
      <title>Orders | Kadai</title>
      <h1>Your orders</h1>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>You have no orders yet.</p>}
      <ul className="order-list">
        {data?.orders.map((order) => (
          <li key={order.id}>
            <div>
              <Link to={`/orders/${order.id}`}>Order {order.orderNumber}</Link>
              <p className="quiet">
                {formatDate(order.placedAt)}: {order.items.map((item) => item.name).join(", ")}
              </p>
            </div>
            <span>{STATUS_TITLES[order.status]}</span>
            <strong>{formatPrice(order.total, order.currency)}</strong>
          </li>
        ))}
      </ul>
      {data && data.total > data.size && (
        <nav className="pages" aria-label="Pages">
          <button className="button button-white" disabled={page === 0} onClick={() => setPage(page - 1)}>
            Newer
          </button>
          <button className="button button-white" disabled={(page + 1) * data.size >= data.total} onClick={() => setPage(page + 1)}>
            Older
          </button>
        </nav>
      )}
    </>
  );
}
