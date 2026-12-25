import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { OrderItems, Progress } from "../orders/OrderParts.jsx";
import { WAITING } from "../orders/orderHooks.js";
import { canBeCancelled, STATUS_TITLES } from "../orders/statusTexts.js";
import { useAdminChange, useAdminList, useAdminOrder } from "./adminHooks.js";
import { isRefundOpen, PAYMENT_TITLES } from "./paymentTexts.js";
import { SagaHistory } from "./SagaHistory.jsx";
import { noteForAdmin } from "./sagaTexts.js";

export function AdminOrderPage() {
  const { id } = useParams();
  const { data: order, error } = useAdminOrder(id);

  if (!order) {
    return error ? <ErrorMessage error={error} /> : <p>Loading...</p>;
  }
  const progressForAdmin = order.progress.map((step) => ({ ...step, note: noteForAdmin(step.note) }));
  return (
    <>
      <title>{`${order.orderNumber} | Kadai admin`}</title>
      <p>
        <Link to="/admin/orders">Orders</Link> / {order.orderNumber}
      </p>
      <div role="status">
        <h1>{STATUS_TITLES[order.status]}</h1>
      </div>
      <p className="quiet">
        Order {order.orderNumber}, placed {formatDateTime(order.placedAt)}
      </p>
      <div className="checkout-layout">
        <section>
          {order.status === "CONFIRMED" && <ShipForm order={order} />}
          {order.status === "SHIPPED" && <DeliveredButton order={order} />}
          <h2>History</h2>
          <Progress order={{ ...order, progress: progressForAdmin }} />
          {/* key: after each new status, load the events again */}
          <SagaHistory key={order.status} orderId={order.id} />
        </section>
        <aside>
          <OrderItems order={order} />
          <p>Mobile number: {order.address.mobile}</p>
          <p>
            <Link to={`/admin/customers/${order.customerId}`}>Open the customer</Link>
          </p>
          <PaymentText order={order} />
          {canBeCancelled(order.status) && <CancelButton order={order} />}
        </aside>
      </div>
    </>
  );
}

/** The payment is in another service. It changes a moment after the order, so we ask again. */
function PaymentText({ order }) {
  const { data, error } = useAdminList("/api/admin/payments", `orderId=${order.id}`,
    (list) => WAITING.includes(order.status) || list.payments.some(isRefundOpen));
  const payment = data?.payments[0];
  return (
    <>
      <ErrorMessage error={error} />
      {payment && (
        <p>
          Payment: {PAYMENT_TITLES[payment.status]}
          {payment.refunded > 0 && `, ${formatPrice(payment.refunded, payment.currency)} sent back`}
        </p>
      )}
    </>
  );
}

function ShipForm({ order }) {
  const ship = useAdminChange("POST", `/api/admin/orders/${order.id}/shipment`);

  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    ship.mutate({ courier: form.get("courier"), trackingNumber: form.get("trackingNumber") });
  }

  return (
    <form className="summary" onSubmit={submit}>
      <h2>Pack and send</h2>
      <Field label="Courier" name="courier" maxLength={50} placeholder="Blue Dart" error={ship.error?.fieldErrors?.courier} />
      <Field label="Tracking number" name="trackingNumber" maxLength={50} error={ship.error?.fieldErrors?.trackingNumber} />
      <ErrorMessage error={ship.error} />
      <button className="button" disabled={ship.isPending}>
        Mark as shipped
      </button>
      <p className="quiet">The customer gets an email with the tracking number.</p>
    </form>
  );
}

function DeliveredButton({ order }) {
  const deliver = useAdminChange("POST", `/api/admin/orders/${order.id}/delivery`);
  return (
    <div className="notice">
      <p>Sent with {order.courier}. Did the parcel arrive?</p>
      <ErrorMessage error={deliver.error} />
      <button className="button" disabled={deliver.isPending} onClick={() => deliver.mutate()}>
        Mark as delivered
      </button>
    </div>
  );
}

/** A paid order gets a refund. payment-service does it when it receives the event. */
function CancelButton({ order }) {
  const cancel = useAdminChange("POST", `/api/admin/orders/${order.id}/cancellation`);
  const isPaid = order.status === "CONFIRMED";
  const text = isPaid ? `Cancel and refund ${formatPrice(order.total, order.currency)}` : "Cancel order";

  function ask() {
    if (window.confirm(`${text}? Order ${order.orderNumber} cannot be opened again.`)) {
      cancel.mutate();
    }
  }

  return (
    <>
      <ErrorMessage error={cancel.error} />
      <button className="button button-red" disabled={cancel.isPending} onClick={ask}>
        {text}
      </button>
    </>
  );
}
