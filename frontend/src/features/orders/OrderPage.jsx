import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate, formatDateTime, formatPrice } from "../../shared/formatters.js";
import { useCancelOrder, useOrder, useStartPayment } from "./orderHooks.js";
import { canBeCancelled, nextSteps, STATUS_TITLES } from "./statusTexts.js";

export function OrderPage() {
  const { id } = useParams();
  const { data: order, error } = useOrder(id);

  if (error && !order) {
    return <ErrorMessage error={error} />;
  }
  if (!order) {
    return <p>Loading...</p>;
  }
  return (
    <>
      <title>{`Order ${order.orderNumber} | Kadai`}</title>
      <p>
        <Link to="/search">Continue shopping</Link>
      </p>
      {/* role="status": a screen reader says it when the status changes */}
      <div role="status">
        <h1>{STATUS_TITLES[order.status]}</h1>
      </div>
      <p className="quiet">
        Order {order.orderNumber}, placed {formatDate(order.placedAt)}. We email you at each step.
      </p>
      <div className="checkout-layout">
        <section>
          <PayButton order={order} />
          <h2>Progress</h2>
          <Progress order={order} />
        </section>
        <aside>
          <OrderItems order={order} />
          {canBeCancelled(order.status) && <CancelButton order={order} />}
        </aside>
      </div>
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
      <button className="button" onClick={() => startPayment.mutate()} disabled={startPayment.isPending}>
        Pay {formatPrice(order.total, order.currency)}
      </button>
    </div>
  );
}

function Progress({ order }) {
  return (
    <ol className="progress">
      {order.progress.map((step, index) => (
        <li key={index} className="done">
          <strong>{STATUS_TITLES[step.status]}</strong>
          <p className="quiet">
            {step.note} {formatDateTime(step.changedAt)}
          </p>
          {step.status === "SHIPPED" && <p>Tracking number: {order.trackingNumber}</p>}
        </li>
      ))}
      {nextSteps(order.status).map((status) => (
        <li key={status}>{STATUS_TITLES[status]}</li>
      ))}
    </ol>
  );
}

function OrderItems({ order }) {
  const { fullName, street, city, pinCode } = order.address;
  return (
    <div className="summary">
      <h2>Items</h2>
      {order.items.map((item) => (
        <p key={item.productId} className="summary-line">
          <span>
            {item.name}, {item.quantity}
          </span>
          <strong>{formatPrice(item.price * item.quantity, order.currency)}</strong>
        </p>
      ))}
      <p className="summary-line summary-total">
        <span>Total</span> <strong>{formatPrice(order.total, order.currency)}</strong>
      </p>
      <h3>Deliver to</h3>
      <p>
        {fullName}, {street}, {city} {pinCode}
      </p>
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
      <button className="button button-red" onClick={cancel} disabled={cancelOrder.isPending}>
        Cancel order
      </button>
      <p className="quiet">You can cancel until the order ships. We refund the full amount.</p>
    </>
  );
}
