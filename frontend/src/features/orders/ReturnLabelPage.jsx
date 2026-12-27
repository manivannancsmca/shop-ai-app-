import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { LogoMark } from "../../shop/Logo.jsx";
import { useOrder, useReturns } from "./orderHooks.js";
import { PrintActions } from "./PrintActions.jsx";

/** The customer prints this label and puts it on the box, so our team sees at once which return it is. */
export function ReturnLabelPage() {
  const { id, returnId } = useParams();
  const { data: order, error: orderError } = useOrder(id);
  const { data, error: returnsError } = useReturns(id);
  const error = orderError ?? returnsError;

  if (!order || !data) {
    return error ? <ErrorMessage error={error} /> : <Loading shape="text" />;
  }
  const orderPage = `/orders/${order.id}`;
  const orderReturn = data.returns.find((other) => String(other.id) === returnId);
  // Before our team accepts the return, the customer must keep the product. After it arrived, nobody needs a label
  const hasLabel = orderReturn?.status === "ACCEPTED";
  return (
    <>
      <title>{hasLabel ? `Kadai return ${orderReturn.returnNumber}` : "Return | Kadai"}</title>
      <Breadcrumb links={[{ to: "/orders", text: "Orders" }, { to: orderPage, text: order.orderNumber }]}
        current="Return label" />
      {hasLabel ? (
        <>
          <PrintActions orderPage={orderPage} />
          <Label order={order} orderReturn={orderReturn} />
        </>
      ) : (
        <p className="notice">
          There is no label for this return now. <Link to={orderPage}>Back to the order</Link>
        </p>
      )}
    </>
  );
}

function Label({ order, orderReturn }) {
  const { fullName, street, city, pinCode } = order.address;
  return (
    <article className="card print-page return-label">
      <p className="print-shop">
        <LogoMark /> Return to Kadai
      </p>
      <h1>{orderReturn.returnNumber}</h1>
      <p>
        {orderReturn.productName}, {orderReturn.quantity}
        <br />
        Order {order.orderNumber}
      </p>
      <h2>From</h2>
      <address>
        {fullName}
        <br />
        {street}
        <br />
        {city} {pinCode}
      </address>
    </article>
  );
}
