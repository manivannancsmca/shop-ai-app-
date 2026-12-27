import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate } from "../../shared/formatters.js";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { LogoMark } from "../../shop/Logo.jsx";
import { formatAmount, paidAt } from "./billTexts.js";
import { useOrder } from "./orderHooks.js";
import { STATUS_TITLES } from "./statusTexts.js";

/** The browser prints this page, or saves it as a PDF. On paper there is only the bill (see bill.css). */
export function BillPage() {
  const { id } = useParams();
  const { data: order, error } = useOrder(id);

  if (error && !order) {
    return <ErrorMessage error={error} />;
  }
  if (!order) {
    return <Loading shape="text" />;
  }
  const orderPage = `/orders/${order.id}`;
  return (
    <>
      {/* The browser uses the title as the name of the PDF file */}
      <title>{`Kadai bill ${order.orderNumber}`}</title>
      <Breadcrumb links={[{ to: "/orders", text: "Orders" }, { to: orderPage, text: order.orderNumber }]} current="Bill" />
      {paidAt(order) ? (
        <>
          <div className="bill-actions">
            <Button icon="document" onClick={() => window.print()}>
              Print or save as PDF
            </Button>
            <Link className="more-link" to={orderPage}>
              Back to the order <Icon name="arrow" />
            </Link>
          </div>
          <Bill order={order} />
        </>
      ) : (
        <p className="notice">
          This order is not paid, so there is no bill. <Link to={orderPage}>Back to the order</Link>
        </p>
      )}
    </>
  );
}

function Bill({ order }) {
  const { address, currency } = order;
  const isRefund = order.status === "REFUND_PENDING" || order.status === "REFUNDED";
  return (
    <article className="card bill">
      <header>
        <p className="bill-shop">
          <LogoMark /> Kadai
        </p>
        <h1>Bill</h1>
      </header>
      <div className="bill-facts">
        <section>
          <h2>Customer</h2>
          <address>
            {address.fullName}
            <br />
            {address.street}
            <br />
            {address.city} {address.pinCode}
          </address>
        </section>
        <dl>
          <dt>Order</dt>
          <dd>{order.orderNumber}</dd>
          <dt>Ordered on</dt>
          <dd>{formatDate(order.placedAt)}</dd>
          <dt>Paid on</dt>
          <dd>{formatDate(paidAt(order))}</dd>
          {isRefund && (
            <>
              <dt>Order cancelled</dt>
              <dd>{STATUS_TITLES[order.status]}</dd>
            </>
          )}
        </dl>
      </div>
      <BillTable order={order} />
      <p>All taxes are included in the prices. Delivery is free.</p>
      <p className="quiet">
        All amounts are in {currency}. This is a bill for your order, and not a tax invoice. A refund after a return is
        not on it.
      </p>
    </article>
  );
}

function BillTable({ order }) {
  const { items, discount, total, couponCode, currency } = order;
  return (
    <table>
      <thead>
        <tr>
          <th>Product</th>
          <th>Price</th>
          <th>Quantity</th>
          <th>Amount</th>
        </tr>
      </thead>
      <tbody>
        {items.map((item) => (
          <tr key={item.productId}>
            <td>
              {item.name}
              <small>{item.sku}</small>
            </td>
            <td>{formatAmount(item.price, currency)}</td>
            <td>{item.quantity}</td>
            <td>{formatAmount(item.price * item.quantity, currency)}</td>
          </tr>
        ))}
      </tbody>
      <tfoot>
        {discount > 0 && (
          <>
            <TotalRow name="Products" amount={formatAmount(total + discount, currency)} />
            <TotalRow name={`Coupon ${couponCode}`} amount={`-${formatAmount(discount, currency)}`} />
          </>
        )}
        <TotalRow name="Total" amount={formatAmount(total, currency)} />
      </tfoot>
    </table>
  );
}

function TotalRow({ name, amount }) {
  return (
    <tr>
      <th colSpan={3} scope="row">
        {name}
      </th>
      <td>{amount}</td>
    </tr>
  );
}
