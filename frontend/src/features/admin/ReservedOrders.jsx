import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useAdminList } from "./adminHooks.js";

const MAX_ORDERS = 50; // the same number as in ReservationRepository.java
const TEXTS = { RESERVED: "Waits for the payment", COMMITTED: "Paid, not shipped yet" };

/** The orders that hold the reserved pieces of one product, the oldest first. */
export function ReservedOrders({ productId }) {
  const { data: reservations, error } = useAdminList(`/api/admin/stock/${productId}/reservations`);
  return (
    <section className="panel-box reserved-orders">
      <h3>Reserved for these orders</h3>
      <ErrorMessage error={error} />
      {!reservations && !error && <Loading shape="text" />}
      <ul className="message-list">
        {reservations?.map(({ orderId, quantity, status }) => (
          <li key={orderId} className="summary-line">
            <span>
              <Link to={`/admin/orders/${orderId}`}>KD-{orderId}</Link>
              <br />
              <span className="quiet">{TEXTS[status]}</span>
            </span>
            <strong>{quantity === 1 ? "1 piece" : `${quantity} pieces`}</strong>
          </li>
        ))}
      </ul>
      {reservations?.length === MAX_ORDERS && <p className="quiet">These are the {MAX_ORDERS} oldest orders. There can be more.</p>}
    </section>
  );
}
