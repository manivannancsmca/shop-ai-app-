import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate, formatPrice } from "../../shared/formatters.js";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Button } from "../../shop/Button.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useCancelOrder, useOrder, useStartPayment } from "./orderHooks.js";
import { OrderItems, Progress } from "./OrderParts.jsx";
import { Returns } from "./Returns.jsx";
import { canBeCancelled, STATUS_TITLES } from "./statusTexts.js";

export function OrderPage() {
  const { id } = useParams();
  const { data: order, error } = useOrder(id);

  if (error && !order) {
    return <ErrorMessage error={error} />;
  }
  if (!order) {
    return <Loading />;
  }
  return (
    <>
      <title>{`Order ${order.orderNumber} | Kadai`}</title>
      <Breadcrumb links={[{ to: "/", text: "Home" }, { to: "/orders", text: "Orders" }]} current={order.orderNumber} />
      <div className="order-title">
        {/* role="status": a screen reader says it when the status changes */}
        <div role="status">
          <h1>{STATUS_TITLES[order.status]}</h1>
        </div>
        <Link to="/search">Continue shopping</Link>
      </div>
      <p className="quiet">
        Order {order.orderNumber}, placed {formatDate(order.placedAt)}. We email you at each step.
      </p>
      <div className="checkout-layout">
        <section className="card">
          <PayButton order={order} />
          <h2>Progress</h2>
          <Progress order={order} />
          {order.status === "DELIVERED" && <Returns order={order} />}
          {order.status === "DELIVERED" && <ReviewLinks order={order} />}
        </section>
        <aside>
          <OrderItems order={order} />
          {canBeCancelled(order.status) && <CancelButton order={order} />}
        </aside>
      </div>
    </>
  );
}

function ReviewLinks({ order }) {
  return (
    <>
      <h2>Do you like it?</h2>
      <ul>
        {order.items.map((item) => (
          <li key={item.productId}>
            <Link to={`/products/${item.productId}#reviews`}>Review {item.name}</Link>
          </li>
        ))}
      </ul>
    </>
  );
}

function PayButton({ order }) {
  const startPayment = useStartPayment(order.id);

  if (order.status === "PLACED") {
    return <p className="notice">We are checking the stock. You can pay in a moment.</p>;
  }
  if (order.status !== "STOCK_RESERVED") {
    return null;
  }
  return (
    <div className="notice">
      <p>Please pay within 15 minutes after you placed the order. After that, we cancel it.</p>
      <ErrorMessage error={startPayment.error} />
      <Button icon="card" onClick={() => startPayment.mutate()} disabled={startPayment.isPending}>
        Pay {formatPrice(order.total, order.currency)}
      </Button>
    </div>
  );
}

function CancelButton({ order }) {
  const cancelOrder = useCancelOrder(order.id);

  function cancel() {
    if (window.confirm(`Cancel order ${order.orderNumber}?`)) {
      cancelOrder.mutate();
    }
  }

  return (
    <>
      <ErrorMessage error={cancelOrder.error} />
      <Button variant="red" onClick={cancel} disabled={cancelOrder.isPending}>
        Cancel order
      </Button>
      <p className="quiet">You can cancel until the order ships. We refund the full amount.</p>
    </>
  );
}
