import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { useOrders } from "./orderHooks.js";
import { OrderList } from "./OrderParts.jsx";

export function OrdersPage() {
  const [page, setPage] = useState(0);
  const { data, error } = useOrders(page);

  return (
    <>
      <title>Orders | Kadai</title>
      <h1>Your orders</h1>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>You have no orders yet.</p>}
      {data && <OrderList orders={data.orders} />}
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
