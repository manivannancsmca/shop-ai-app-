import { useRef } from "react";
import { Link, Navigate, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate, formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Button } from "../../shop/Button.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { Pagination } from "../../shop/Pagination.jsx";
import { usePhotoIds } from "../catalogue/catalogueHooks.js";
import { useOrders } from "./orderHooks.js";
import { StatusBadge } from "./StatusBadge.jsx";
import { isOnItsWay } from "./statusTexts.js";

const PICTURES = 3; // for each order

export function OrdersPage() {
  // The page is in the address, so it is still there when the customer opens an order and comes back
  const [params, setParams] = useSearchParams();
  const page = Math.max(0, Math.trunc(Number(params.get("page"))) || 0); // 0 if somebody wrote "abc"
  const { data, error, isPlaceholderData } = useOrders(page);
  const title = useRef(null);

  function goToPage(number) {
    setParams(number > 0 ? { page: number } : {});
    title.current.focus(); // the new list starts at the top, and the keyboard too
  }

  if (data?.total > 0 && data.orders.length === 0 && !isPlaceholderData) {
    // The number in the address is too high
    return <Navigate to={`/orders?page=${Math.ceil(data.total / data.size) - 1}`} replace />;
  }

  return (
    <>
      <title>Orders | Kadai</title>
      <div className="cart-head">
        <div>
          <h1 ref={title} tabIndex={-1}>Your orders</h1>
          {data?.total > 0 && (
            <p className="quiet">{data.total === 1 ? "1 order" : `${data.total} orders, the newest first`}</p>
          )}
        </div>
        {data?.total > 0 && (
          <Link className="more-link" to="/search">
            Continue shopping <Icon name="arrow" />
          </Link>
        )}
      </div>
      <ErrorMessage error={error} />
      {!data && !error && <Loading shape="lines" />}
      {data?.total === 0 && <EmptyState icon="box" text="You have no orders yet." to="/search" linkText="See all products" />}
      {data?.orders.length > 0 && <OrderCards orders={data.orders} isOld={isPlaceholderData} />}
      {data && (
        <Pagination page={page} size={data.size} total={data.total} onChange={goToPage} previousText="Newer"
          nextText="Older" />
      )}
    </>
  );
}

function OrderCards({ orders, isOld }) {
  const photoIds = usePhotoIds(orders.flatMap((order) => order.items.slice(0, PICTURES).map((item) => item.productId)));
  return (
    <ul className="order-cards" aria-busy={isOld}>
      {orders.map((order) => (
        <li key={order.id}>
          <OrderCard order={order} photoIds={photoIds} />
        </li>
      ))}
    </ul>
  );
}

/** The link in the title covers the whole card, so a click anywhere opens the order. */
function OrderCard({ order, photoIds }) {
  const more = order.items.length - PICTURES;
  return (
    <article className="order-card">
      <div className="order-card-head">
        <h2>
          <Link to={`/orders/${order.id}`}>Order {order.orderNumber}</Link>
        </h2>
        <StatusBadge status={order.status} />
      </div>
      <div className="order-photos">
        {order.items.slice(0, PICTURES).map((item) => (
          <ProductPicture key={item.productId} name={item.name} photoId={photoIds.get(item.productId)} />
        ))}
        {more > 0 && <span className="quiet">+{more}</span>}
      </div>
      <p className="order-names">{order.items.map((item) => item.name).join(", ")}</p>
      <div className="order-card-end">
        <strong>{formatPrice(order.total, order.currency)}</strong>
        <p className="quiet">{formatDate(order.placedAt)}</p>
        {order.deliveryTime && isOnItsWay(order.status) && (
          <p className="delivery-note">
            <Icon name="truck" /> {order.deliveryTime}
          </p>
        )}
        {order.status === "STOCK_RESERVED" && (
          <Button as={Link} size="small" icon="card" to={`/orders/${order.id}`}
            aria-label={`Pay now: order ${order.orderNumber}`}>
            Pay now
          </Button>
        )}
      </div>
    </article>
  );
}
