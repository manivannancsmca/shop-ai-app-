import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate } from "../../shared/formatters.js";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { LogoMark } from "../../shop/Logo.jsx";
import { PrintActions } from "../orders/PrintActions.jsx";
import { isToSend } from "../orders/statusTexts.js";
import { useAdminOrder } from "./adminHooks.js";

/** Our team prints this list, takes the products from the shelf and ticks them. */
export function PackingListPage() {
  const { id } = useParams();
  const { data: order, error } = useAdminOrder(id);

  if (!order) {
    return error ? <ErrorMessage error={error} /> : <Loading shape="text" />;
  }
  const orderPage = `/admin/orders/${order.id}`;
  return (
    <>
      <title>{`Kadai packing list ${order.orderNumber}`}</title>
      <Breadcrumb links={[{ to: "/admin/orders", text: "Orders" }, { to: orderPage, text: order.orderNumber }]}
        current="Packing list" />
      {isToSend(order.status) ? (
        <>
          <PrintActions orderPage={orderPage} />
          <PackingList order={order} />
        </>
      ) : (
        <p className="notice">
          Only a paid order that is not sent yet has a packing list. <Link to={orderPage}>Back to the order</Link>
        </p>
      )}
    </>
  );
}

/** There are no prices on it, because the parcel can be a present. */
function PackingList({ order }) {
  const { address, items } = order;
  const pieces = items.reduce((sum, item) => sum + item.quantity, 0);
  return (
    <article className="card print-page bill">
      <header>
        <p className="print-shop">
          <LogoMark /> Kadai
        </p>
        <h1>Packing list</h1>
      </header>
      <div className="bill-facts">
        <section>
          <h2>Send to</h2>
          <address>
            {address.fullName}
            <br />
            {address.street}
            <br />
            {address.city} {address.pinCode}
            <br />
            Mobile number: {address.mobile}
          </address>
        </section>
        <dl>
          <dt>Order</dt>
          <dd>{order.orderNumber}</dd>
          <dt>Ordered on</dt>
          <dd>{formatDate(order.placedAt)}</dd>
          {order.deliveryTime && (
            <>
              <dt>Bring it on</dt>
              <dd>{order.deliveryTime}</dd>
            </>
          )}
          <dt>Pieces</dt>
          <dd>{pieces}</dd>
        </dl>
      </div>
      <table>
        <thead>
          <tr>
            <th>Product</th>
            <th>Quantity</th>
            <th>In the box</th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.productId}>
              <td>
                {item.name}
                <small>{item.sku}</small>
              </td>
              <td>{item.quantity}</td>
              <td>
                <span className="tick-box" />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </article>
  );
}
