import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { nextSteps, STATUS_TITLES } from "./statusTexts.js";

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
