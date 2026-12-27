import { useEffect, useState } from "react";
import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate, formatPrice, formatTimeLeft } from "../../shared/formatters.js";
import { serverNow } from "../../shared/httpClient.js";
import { ProductLine } from "../../shared/ProductLine.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { usePhotoIds } from "../catalogue/catalogueHooks.js";
import { paidAt } from "./billTexts.js";
import { useCancelOrder, useOrder, usePayment } from "./orderHooks.js";
import { OrderAgain } from "./OrderAgain.jsx";
import { OrderTotal, Progress } from "./OrderParts.jsx";
import { Returns } from "./Returns.jsx";
import { canBeCancelled, isOnItsWay, STATUS_TITLES } from "./statusTexts.js";

const TIME_TO_PAY = 15 * 60 * 1000; // the same as order.payment-timeout in order-service

export function OrderPage() {
  const { id } = useParams();
  const { data: order, error } = useOrder(id);

  if (error && !order) {
    return <ErrorMessage error={error} />;
  }
  if (!order) {
    return <Loading shape="text" />;
  }
  return (
    <>
      <title>{`Order ${order.orderNumber} | Kadai`}</title>
      <Breadcrumb links={[{ to: "/", text: "Home" }, { to: "/orders", text: "Orders" }]} current={order.orderNumber} />
      <div className="cart-head">
        <div>
          {/* role="status": a screen reader says it when the status changes */}
          <div role="status">
            <h1>{STATUS_TITLES[order.status]}</h1>
          </div>
          <p className="quiet">
            Order {order.orderNumber}, placed {formatDate(order.placedAt)}. We email you at each step.
          </p>
          {order.deliveryTime && isOnItsWay(order.status) && (
            <p className="delivery-note">
              <Icon name="truck" /> Delivery on {order.deliveryTime}
            </p>
          )}
        </div>
        <Link className="more-link" to="/search">
          Continue shopping <Icon name="arrow" />
        </Link>
      </div>
      <PayBox order={order} />
      <section className="card order-steps">
        <h2 className="visually-hidden">Progress</h2>
        <Progress order={order} />
      </section>
      <div className="checkout-layout">
        <div>
          <Items order={order} />
          {order.status === "DELIVERED" && (
            <div className="card order-returns">
              <Returns order={order} />
            </div>
          )}
        </div>
        <aside className="summary">
          <h2>Order summary</h2>
          <OrderTotal order={order} />
          {paidAt(order) && (
            <p className="bill-link">
              <Link className="more-link" to={`/orders/${order.id}/bill`}>
                <Icon name="document" /> Bill to print
              </Link>
            </p>
          )}
          {canBeCancelled(order.status) ? <CancelButton order={order} /> : <OrderAgain order={order} />}
        </aside>
      </div>
    </>
  );
}

function Items({ order }) {
  const photoIds = usePhotoIds(order.items.map((item) => item.productId));
  return (
    <section>
      <h2 className="visually-hidden">Items</h2>
      <ul className="order-list item-lines">
        {order.items.map((item) => (
          <li key={item.productId}>
            <ProductLine name={item.name} photoId={photoIds.get(item.productId)}>
              <strong>{item.name}</strong>
              <p className="quiet">
                {item.quantity} × {formatPrice(item.price, order.currency)}
              </p>
            </ProductLine>
            {order.status === "DELIVERED" && (
              <Link to={`/products/${item.productId}#reviews`} aria-label={`Review ${item.name}`}>
                Write a review
              </Link>
            )}
            <strong>{formatPrice(item.price * item.quantity, order.currency)}</strong>
          </li>
        ))}
      </ul>
    </section>
  );
}

function PayBox({ order }) {
  if (order.status === "PLACED") {
    return <p className="notice">We are checking the stock. You can pay in a moment.</p>;
  }
  if (order.status !== "STOCK_RESERVED") {
    return null;
  }
  return <PayInTime order={order} />;
}

/** The button to pay, and the time until the server cancels the order. After that time there is no button. */
function PayInTime({ order }) {
  const { start, isPaid } = usePayment(order);
  const timeLeft = useTimeLeft(new Date(order.placedAt).getTime() + TIME_TO_PAY);

  if (isPaid) {
    return (
      <p className="notice" role="status">
        Thank you for your payment. We confirm your order in a moment.
      </p>
    );
  }
  if (timeLeft <= 0) {
    return <p className="notice">The time to pay is over. We cancel this order in a moment.</p>;
  }
  return (
    <div className="notice pay-box">
      <p>
        {/* role="timer": a screen reader does not say every second */}
        <span className="timer" role="timer">
          Time left to pay <strong>{formatTimeLeft(timeLeft)}</strong>
        </span>{" "}
        After that, we cancel the order.
      </p>
      <Button icon="card" onClick={() => start.mutate(Math.floor(timeLeft / 1000))} disabled={start.isPending}>
        Pay {formatPrice(order.total, order.currency)}
      </Button>
      <ErrorMessage error={start.error} />
    </div>
  );
}

/** The milliseconds until this time. The component shows again each second. */
function useTimeLeft(until) {
  const [now, setNow] = useState(serverNow);

  useEffect(() => {
    const timer = setInterval(() => setNow(serverNow()), 1000);
    return () => clearInterval(timer);
  }, []);

  return until - now;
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
