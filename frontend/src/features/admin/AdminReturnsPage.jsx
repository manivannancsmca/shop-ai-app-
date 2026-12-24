import { useState } from "react";
import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { isRefundPending } from "../orders/orderHooks.js";
import { RETURN_TITLES } from "../orders/statusTexts.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { PageButtons } from "./PageButtons.jsx";

/** The colour of the badge. A status without a tone is grey. */
const RETURN_TONES = { REQUESTED: "warning", ACCEPTED: "warning", REFUND_PENDING: "warning", REFUNDED: "success", REFUSED: "error" };

export function AdminReturnsPage() {
  const [params, setParams] = useSearchParams();
  // The refund takes a few seconds, so we ask again until it is done
  const { data, error } = useAdminList("/api/admin/returns", params, (list) => list.returns.some(isRefundPending));

  function chooseStatus(event) {
    setParams(event.target.value ? { status: event.target.value } : {});
  }

  return (
    <>
      <title>Returns | Kadai admin</title>
      <h1>Returns</h1>
      <p className="quiet">
        Check the product when the parcel arrives. The refund starts at once, and the pieces can be sold again.
      </p>
      <div className="admin-filters">
        <Field as="select" label="Status" value={params.get("status") ?? ""} onChange={chooseStatus} required={false}>
          <option value="">All</option>
          {Object.entries(RETURN_TITLES).map(([status, title]) => (
            <option key={status} value={status}>
              {title}
            </option>
          ))}
        </Field>
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no returns here.</p>}
      {data?.returns.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Return</th>
                <th>Changed</th>
                <th className="number">Refund</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {data.returns.map((orderReturn) => (
                <ReturnRow key={orderReturn.id} orderReturn={orderReturn} />
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <PageButtons list={data} />}
    </>
  );
}

function ReturnRow({ orderReturn }) {
  return (
    <tr>
      <td>
        <strong>{orderReturn.returnNumber}</strong>: {orderReturn.productName}, {orderReturn.quantity}
        <p>
          <Link to={`/admin/orders/${orderReturn.orderId}`}>Order KD-{orderReturn.orderId}</Link>
        </p>
        <p className="review-text">{orderReturn.reason}</p>
        {orderReturn.answer && <p className="review-text">Our answer: {orderReturn.answer}</p>}
      </td>
      <td>{formatDateTime(orderReturn.updatedAt)}</td>
      <td className="number">{formatPrice(orderReturn.refundAmount, orderReturn.currency)}</td>
      <td>
        <Badge tone={RETURN_TONES[orderReturn.status]}>{RETURN_TITLES[orderReturn.status]}</Badge>
      </td>
      <td>
        <ReturnActions orderReturn={orderReturn} />
      </td>
    </tr>
  );
}

/** A new return can be accepted, an accepted one can arrive. Both can be refused. */
function ReturnActions({ orderReturn }) {
  const { id, status, version, returnNumber } = orderReturn;
  const [isRefusing, setIsRefusing] = useState(false);
  const accept = useAdminChange("POST", `/api/admin/returns/${id}/accept`);
  const receive = useAdminChange("POST", `/api/admin/returns/${id}/receive`);

  if (status !== "REQUESTED" && status !== "ACCEPTED") {
    return null;
  }
  if (isRefusing) {
    return <RefuseForm orderReturn={orderReturn} onClose={() => setIsRefusing(false)} />;
  }

  function askAndReceive() {
    const money = formatPrice(orderReturn.refundAmount, orderReturn.currency);
    if (window.confirm(`Return ${returnNumber}: is the product here and complete? We refund ${money}.`)) {
      receive.mutate({ version });
    }
  }

  return (
    <>
      <ErrorMessage error={accept.error ?? receive.error} />
      {status === "REQUESTED" && (
        <button className="button button-white" disabled={accept.isPending} onClick={() => accept.mutate({ version })}>
          Accept
        </button>
      )}
      {status === "ACCEPTED" && (
        <button className="button button-white" disabled={receive.isPending} onClick={askAndReceive}>
          Arrived, refund
        </button>
      )}{" "}
      <button className="link-button" onClick={() => setIsRefusing(true)}>
        Refuse
      </button>
    </>
  );
}

function RefuseForm({ orderReturn, onClose }) {
  const refuse = useAdminChange("POST", `/api/admin/returns/${orderReturn.id}/refuse`);

  function submit(event) {
    event.preventDefault();
    refuse.mutate({ version: orderReturn.version, answer: new FormData(event.target).get("answer") });
  }

  return (
    <form onSubmit={submit}>
      <Field as="textarea" label="Why? The customer reads this" name="answer" rows={3} maxLength={500}
        error={refuse.error?.fieldErrors?.answer} autoFocus />
      <ErrorMessage error={refuse.error} />
      <button className="button button-red" disabled={refuse.isPending}>
        Refuse return
      </button>{" "}
      <button type="button" className="link-button" onClick={onClose}>
        Close
      </button>
    </form>
  );
}
