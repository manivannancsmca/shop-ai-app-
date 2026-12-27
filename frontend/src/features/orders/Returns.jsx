import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDate, formatPrice } from "../../shared/formatters.js";
import { Button } from "../../shop/Button.jsx";
import { useCancelReturn, useRequestReturn, useReturns } from "./orderHooks.js";
import { ReturnParcel } from "./ReturnParcel.jsx";
import { RETURN_TITLES } from "./statusTexts.js";

/** The products of a delivered order that the customer sends back, and the form for a new return. */
export function Returns({ order }) {
  const { data, error } = useReturns(order.id);
  const [isFormOpen, setIsFormOpen] = useState(false);

  if (!data) {
    return <ErrorMessage error={error} />;
  }
  // Each product can be returned once
  const items = order.items.filter((item) => !data.returns.some((old) => old.productId === item.productId));
  const isInTime = new Date(data.returnUntil) > new Date();

  return (
    <section>
      <h2>Returns</h2>
      <ul className="message-list">
        {data.returns.map((orderReturn) => (
          <ReturnLine key={orderReturn.id} orderReturn={orderReturn} />
        ))}
      </ul>
      {!isInTime && <p className="quiet">The time to return a product ended on {formatDate(data.returnUntil)}.</p>}
      {isInTime && items.length > 0 && !isFormOpen && (
        <>
          <p className="quiet">You can return a product until {formatDate(data.returnUntil)}.</p>
          <Button variant="white" icon="return" onClick={() => setIsFormOpen(true)}>
            Return a product
          </Button>
        </>
      )}
      {isInTime && items.length > 0 && isFormOpen && (
        <ReturnForm order={order} items={items} onClose={() => setIsFormOpen(false)} />
      )}
    </section>
  );
}

function ReturnLine({ orderReturn }) {
  const { status, returnNumber, answer, trackingNumber } = orderReturn;
  const money = formatPrice(orderReturn.refundAmount, orderReturn.currency);
  const cancel = useCancelReturn(orderReturn.orderId);
  const canBeCancelled = status === "REQUESTED" || (status === "ACCEPTED" && !trackingNumber);

  function askAndCancel() {
    if (window.confirm(`Cancel the return of ${orderReturn.productName}? Do this only if you keep the product.`)) {
      cancel.mutate(orderReturn.id);
    }
  }

  return (
    <li>
      <strong role="status">{RETURN_TITLES[status]}</strong>
      <p>
        {orderReturn.productName}, {orderReturn.quantity}
      </p>
      {status === "REQUESTED" && <p className="quiet">Please keep the product until we answer by email.</p>}
      {status === "ACCEPTED" && !trackingNumber && (
        <p>
          Write <strong>{returnNumber}</strong> on the box, or{" "}
          <Link to={`/orders/${orderReturn.orderId}/returns/${orderReturn.id}/label`}>print a label</Link>. Then give it to
          the courier. You do not pay for the parcel. When it is here, we send you {money}.
        </p>
      )}
      {status === "ACCEPTED" && <ReturnParcel orderReturn={orderReturn} />}
      {status === "ACCEPTED" && trackingNumber && <p className="quiet">When it is here, we send you {money}.</p>}
      {status === "REFUND_PENDING" && <p>The product arrived. We are sending you {money}.</p>}
      {status === "REFUNDED" && <p>We sent you {money}.</p>}
      {status === "REFUSED" && <p className="review-text">{answer}</p>}
      <ErrorMessage error={cancel.error} />
      {canBeCancelled && (
        <button className="link-button" disabled={cancel.isPending} onClick={askAndCancel}>
          Cancel this return
        </button>
      )}
    </li>
  );
}

function ReturnForm({ order, items, onClose }) {
  const [productId, setProductId] = useState(items[0].productId);
  const requestReturn = useRequestReturn(order.id, onClose);
  const chosen = items.find((item) => item.productId === productId) ?? items[0];
  const fieldErrors = requestReturn.error?.fieldErrors ?? {};

  function send(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    requestReturn.mutate({
      productId: chosen.productId,
      quantity: Number(form.get("quantity")),
      reason: form.get("reason"),
    });
  }

  return (
    <form className="review-form" onSubmit={send}>
      <Field as="select" label="Product" value={chosen.productId} onChange={(event) => setProductId(Number(event.target.value))}>
        {items.map((item) => (
          <option key={item.productId} value={item.productId}>
            {item.name}
          </option>
        ))}
      </Field>
      {/* "key" starts again with 1 when the customer chooses another product */}
      <Field key={chosen.productId} label={`How many? You bought ${chosen.quantity}`} type="number" name="quantity"
        min={1} max={chosen.quantity} defaultValue={1} error={fieldErrors.quantity} />
      <Field as="textarea" label="Why do you send it back?" name="reason" rows={3} maxLength={500} error={fieldErrors.reason} />
      <ErrorMessage error={requestReturn.error} />
      <Button disabled={requestReturn.isPending}>Send request</Button>{" "}
      <button type="button" className="link-button" onClick={onClose}>
        Close
      </button>
    </form>
  );
}
