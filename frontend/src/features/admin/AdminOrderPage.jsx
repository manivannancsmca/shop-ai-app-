import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { Loading } from "../../shop/Loading.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { OrderItems, Progress } from "../orders/OrderParts.jsx";
import { WAITING } from "../orders/orderHooks.js";
import { StatusBadge } from "../orders/StatusBadge.jsx";
import { canBeCancelled, isToSend } from "../orders/statusTexts.js";
import { useAdminChange, useAdminList, useAdminOrder } from "./adminHooks.js";
import { isRefundOpen, PAYMENT_TITLES } from "./paymentTexts.js";
import { RoutePanel } from "./RoutePanel.jsx";
import { SagaHistory } from "./SagaHistory.jsx";
import { noteForAdmin } from "./sagaTexts.js";
import { markUnsaved, PanelHead } from "./SidePanel.jsx";

/** /admin/orders/7: a wide panel over the order list. */
export function AdminOrderPage() {
  const { id } = useParams();
  return (
    <RoutePanel label="Order" list="/admin/orders" isWide>
      {(close) => <Order key={id} id={id} close={close} />}
    </RoutePanel>
  );
}

function Order({ id, close }) {
  const { data: order, error } = useAdminOrder(id);
  const title = order ? `Order ${order.orderNumber}` : "Order";
  return (
    <>
      <title>{`${order?.orderNumber ?? "Order"} | Kadai admin`}</title>
      <PanelHead title={title} close={close}>
        {order && (
          <div className="order-state">
            <span role="status">
              <StatusBadge status={order.status} />
            </span>
            <span className="quiet">Placed {formatDateTime(order.placedAt)}</span>
          </div>
        )}
      </PanelHead>
      <div className="panel-body">
        {order ? <OrderDetails order={order} /> : error ? <ErrorMessage error={error} /> : <Loading shape="text" />}
      </div>
      <footer className="panel-foot">
        {order && canBeCancelled(order.status) && <CancelButton order={order} />}
        <button type="button" className="button button-white" onClick={close}>
          Close
        </button>
      </footer>
    </>
  );
}

function OrderDetails({ order }) {
  const progressForAdmin = order.progress.map((step) => ({ ...step, note: noteForAdmin(step.note) }));
  return (
    <div className="order-panel">
      <div>
        {isToSend(order.status) && (
          <p>
            <Link to={`/admin/orders/${order.id}/packing-list`}>Packing list to print</Link>
          </p>
        )}
        {order.status === "CONFIRMED" && <PackedButton order={order} />}
        {isToSend(order.status) && <ShipForm order={order} />}
        {order.status === "SHIPPED" && <DeliveredButton order={order} />}
        <OrderItems order={order} />
        <section className="panel-box saga-box">
          {/* key: after each new status, load the events again */}
          <SagaHistory key={order.status} orderId={order.id} />
        </section>
      </div>
      <div>
        <section className="panel-box">
          <h3>History</h3>
          <Progress order={{ ...order, progress: progressForAdmin }} />
        </section>
        <section className="panel-box">
          {order.address.mobile ? (
            <>
              <SectionTitle title="Customer" to={`/admin/customers/${order.customerId}`} linkText="Open the customer" />
              <p>Mobile number: {order.address.mobile}</p>
            </>
          ) : (
            <>
              <h3>Customer</h3>
              <p>This customer deleted the account.</p>
            </>
          )}
          <PaymentText order={order} />
        </section>
      </div>
    </div>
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

function PackedButton({ order }) {
  const pack = useAdminChange("POST", `/api/admin/orders/${order.id}/packing`);
  return (
    <section className="panel-box next-step">
      <h3>Pack</h3>
      <ErrorMessage error={pack.error} />
      <div className="next-step-line">
        <p className="quiet">The customer sees at once that the order is packed. You can also send it without this step.</p>
        <button className="button" disabled={pack.isPending} onClick={() => pack.mutate()}>
          Mark as packed
        </button>
      </div>
    </section>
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
    <form className="panel-box next-step" onSubmit={submit} onInput={markUnsaved}>
      <h3>Send</h3>
      {order.deliveryTime && (
        <p>
          Our own team brings it on <strong>{order.deliveryTime}</strong>.
        </p>
      )}
      <div className="ship-fields">
        <Field label="Courier" name="courier" maxLength={50} placeholder="Blue Dart"
          defaultValue={order.deliveryTime && "Kadai team"} error={ship.error?.fieldErrors?.courier} />
        <Field label="Tracking number" name="trackingNumber" maxLength={50}
          defaultValue={order.deliveryTime && order.orderNumber} error={ship.error?.fieldErrors?.trackingNumber} />
      </div>
      <ErrorMessage error={ship.error} />
      <div className="next-step-line">
        <p className="quiet">The customer gets an email with the tracking number.</p>
        <button className="button" disabled={ship.isPending}>
          Mark as shipped
        </button>
      </div>
    </form>
  );
}

function DeliveredButton({ order }) {
  const deliver = useAdminChange("POST", `/api/admin/orders/${order.id}/delivery`);
  return (
    <section className="panel-box next-step">
      <h3>On its way</h3>
      <ErrorMessage error={deliver.error} />
      <div className="next-step-line">
        <p>Sent with {order.courier}. Did the parcel arrive?</p>
        <button className="button" disabled={deliver.isPending} onClick={() => deliver.mutate()}>
          Mark as delivered
        </button>
      </div>
    </section>
  );
}

/** A paid order gets a refund. payment-service does it when it receives the event. */
function CancelButton({ order }) {
  const cancel = useAdminChange("POST", `/api/admin/orders/${order.id}/cancellation`);
  const text = isToSend(order.status) ? `Cancel and refund ${formatPrice(order.total, order.currency)}` : "Cancel order";

  function ask() {
    if (window.confirm(`${text}? Order ${order.orderNumber} cannot be opened again.`)) {
      cancel.mutate();
    }
  }

  return (
    <>
      <ErrorMessage error={cancel.error} />
      <button type="button" className="button button-red" disabled={cancel.isPending} onClick={ask}>
        {text}
      </button>
    </>
  );
}
