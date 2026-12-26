import { Link } from "react-router";
import { formatDate, formatDateTime, formatPrice } from "../../shared/formatters.js";
import { ProductLine } from "../../shared/ProductLine.jsx";
import { usePhotoIds } from "../catalogue/catalogueHooks.js";
import { StatusBadge } from "./StatusBadge.jsx";
import { nextSteps, STATUS_TITLES } from "./statusTexts.js";

/** One line for each order, with a link to its page and the picture of its first product. */
export function OrderList({ orders }) {
  const photoIds = usePhotoIds(orders.map((order) => order.items[0].productId));
  return (
    <ul className="order-list">
      {orders.map((order) => (
        <li key={order.id}>
          <ProductLine name={order.items[0].name} photoId={photoIds.get(order.items[0].productId)}>
            <Link to={`/orders/${order.id}`}>Order {order.orderNumber}</Link>
            <p className="quiet">
              {formatDate(order.placedAt)}: {order.items.map((item) => item.name).join(", ")}
            </p>
          </ProductLine>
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
        <li key={index} className={step.status === "CANCELLED" ? "done stopped" : "done"}>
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
  const photoIds = usePhotoIds(order.items.map((item) => item.productId));
  return (
    <div className="summary">
      <h2>Items</h2>
      {order.items.map((item) => (
        <div key={item.productId} className="summary-line order-item">
          <ProductLine name={item.name} photoId={photoIds.get(item.productId)}>
            {item.name}, {item.quantity}
          </ProductLine>
          <strong>{formatPrice(item.price * item.quantity, order.currency)}</strong>
        </div>
      ))}
      <OrderTotal order={order} />
    </div>
  );
}

/** The coupon, the total, the address and the chosen delivery time: the end of an order summary. */
export function OrderTotal({ order }) {
  const { fullName, street, city, pinCode } = order.address;
  return (
    <>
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
      {order.deliveryTime && (
        <>
          <h3>Delivery time</h3>
          <p>{order.deliveryTime}</p>
        </>
      )}
    </>
  );
}
