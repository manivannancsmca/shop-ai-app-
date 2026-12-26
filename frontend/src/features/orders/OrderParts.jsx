import { Link } from "react-router";
import { formatDate, formatDateTime, formatPrice } from "../../shared/formatters.js";
import { StatusBadge } from "./StatusBadge.jsx";
import { nextSteps, STATUS_TITLES } from "./statusTexts.js";

/** One line for each order, with a link to its page. */
export function OrderList({ orders }) {
  return (
    <ul className="order-list">
      {orders.map((order) => (
        <li key={order.id}>
          <div>
            <Link to={`/orders/${order.id}`}>Order {order.orderNumber}</Link>
            <p className="quiet">
              {formatDate(order.placedAt)}: {order.items.map((item) => item.name).join(", ")}
            </p>
          </div>
          <StatusBadge status={order.status} />
          <strong>{formatPrice(order.total, order.currency)}</strong>
        </li>
      ))}
    </ul>
  );
}

/** What happened with the order, and what comes next. */
export function Progress({ order }) {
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

/** The items, the total and the address. */
export function OrderItems({ order }) {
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
      {order.discount > 0 && (
        <p className="summary-line">
          <span>Coupon {order.couponCode}</span> <strong>-{formatPrice(order.discount, order.currency)}</strong>
        </p>
      )}
      <p className="summary-line summary-total">
        <span>Total</span> <strong>{formatPrice(order.total, order.currency)}</strong>
      </p>
      <h3>Deliver to</h3>
      {/* The address is empty after the customer deleted the account. */}
      <p>{street ? `${fullName}, ${street}, ${city} ${pinCode}` : fullName}</p>
    </div>
  );
}
