import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { Pagination } from "../../shop/Pagination.jsx";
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
      {!data && !error && <Loading />}
      {data?.total === 0 && <EmptyState icon="box" text="You have no orders yet." to="/search" linkText="See all products" />}
      {data?.orders.length > 0 && <OrderList orders={data.orders} />}
      {data && (
        <Pagination page={page} size={data.size} total={data.total} onChange={setPage} previousText="Newer" nextText="Older" />
      )}
    </>
  );
}
