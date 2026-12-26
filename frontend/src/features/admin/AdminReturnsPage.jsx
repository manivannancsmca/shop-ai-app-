import { useEffect, useRef, useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { isRefundPending } from "../orders/orderHooks.js";
import { RETURN_TITLES } from "../orders/statusTexts.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { ReceiveReturn } from "./ReceiveReturn.jsx";
import { useWaitingTabs } from "./waitingTabs.jsx";

/** The colour of the badge. A status without a tone is grey. */
const RETURN_TONES = { REQUESTED: "warning", ACCEPTED: "warning", REFUND_PENDING: "warning", REFUNDED: "success", REFUSED: "error" };

const TABS = [["", "All"], ...Object.entries(RETURN_TITLES)];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminReturnsPage() {
  const { params, text, status, page, size, change, clear } = useListAddress();
  const tabs = useWaitingTabs(TABS, (tab) => `/admin/returns?status=${tab}`);
  const filter = new URLSearchParams({ q: text, page, size });
  if (status) filter.set("status", status);
  // The refund takes a few seconds, so we ask again until it is done
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/returns", filter, (list) =>
    list.returns.some(isRefundPending),
  );

  return (
    <div className="list-page">
      <title>Returns | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Returns</h1>
          <p className="quiet ai-note">
            Check the product when the parcel arrives. The refund starts at once, and the good pieces can be sold again.
          </p>
        </div>
        <ListSearch name="Returns" placeholder="Return, order or tracking number, product or reason" text={text}
          onSearch={(q) => change({ q }, { replace: true })} />
      </div>
      <section className="card list-box">
        <div className="list-tools only-tabs">
          <ListTabs tabs={tabs} chosen={status} onChoose={(tab) => change({ status: tab })} />
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total} returns found`}
        </p>
        {data?.returns.length > 0 && (
          <ReturnRows key={params.toString()} returns={data.returns} isOld={isPlaceholderData} />
        )}
        {data?.returns.length === 0 && !isPlaceholderData && (
          <div className="list-message">
            <p>{text ? `We found no returns for "${text}".` : "There are no returns here."}</p>
            {(text || status || params.has("page")) && (
              <button className="button button-white" onClick={clear}>
                Show all returns
              </button>
            )}
          </div>
        )}
        {data?.returns.length > 0 && (
          <PageNumbers list={data} onPage={(number) => change({ page: number })}
            onSize={(rows) => change({ size: rows })} />
        )}
      </section>
    </div>
  );
}

function ReturnRows({ returns, isOld }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list return-list" tabIndex={0} role="group" aria-label="Returns" aria-busy={isOld}>
      <table>
        <thead>
          <tr>
            <th>Return and order</th>
            <th>Product and reason</th>
            <th>Changed</th>
            <th className="number">Refund</th>
            <th>Status</th>
            <th>Action</th>
          </tr>
        </thead>
        <tbody>
          {returns.map((orderReturn) => (
            // The admin must read the reason to decide. A finished return needs only one line
            <tr key={orderReturn.id} className={isOpen(orderReturn) ? undefined : "finished"}>
              <td>
                <strong>{orderReturn.returnNumber}</strong>
                <p>
                  <Link to={`/admin/orders/${orderReturn.orderId}`} aria-label={`Order KD-${orderReturn.orderId}`}>
                    KD-{orderReturn.orderId}
                  </Link>
                </p>
              </td>
              <td title={isOpen(orderReturn) ? undefined : listTexts(orderReturn)}>
                {orderReturn.productName}, {orderReturn.quantity}
                <p className="quiet reason">{orderReturn.reason}</p>
                {orderReturn.trackingNumber && <p className="quiet reason">{parcelText(orderReturn)}</p>}
                {orderReturn.damagedQuantity > 0 && <p className="quiet reason">Damaged: {orderReturn.damagedQuantity}</p>}
                {orderReturn.answer && <p className="quiet reason">Our answer: {orderReturn.answer}</p>}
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
          ))}
        </tbody>
      </table>
    </div>
  );
}

function isOpen({ status }) {
  return status === "REQUESTED" || status === "ACCEPTED";
}

/** The mouse shows it, because the line of a finished return is cut. */
function listTexts(orderReturn) {
  const { productName, quantity, reason, trackingNumber, damagedQuantity, answer } = orderReturn;
  return [
    `${productName}, ${quantity}`,
    reason,
    trackingNumber && parcelText(orderReturn),
    damagedQuantity > 0 && `Damaged: ${damagedQuantity}`,
    answer && `Our answer: ${answer}`,
  ].filter(Boolean).join("\n");
}

function parcelText({ courier, trackingNumber }) {
  return `Parcel: ${courier}, ${trackingNumber}`;
}

/** A new return can be accepted, an accepted one can arrive. Both can be refused. */
function ReturnActions({ orderReturn }) {
  const { id, status, version, returnNumber } = orderReturn;
  const [isRefusing, setIsRefusing] = useState(false);
  const [isReceiving, setIsReceiving] = useState(false);
  const accept = useAdminChange("POST", `/api/admin/returns/${id}/accept`);

  if (!isOpen(orderReturn)) {
    return null;
  }

  return (
    <div className="row-actions">
      <ErrorMessage error={accept.error} />
      {status === "REQUESTED" && (
        <button className="button button-white button-small" disabled={accept.isPending} onClick={() => accept.mutate({ version })}>
          Accept
        </button>
      )}
      {status === "ACCEPTED" && (
        <button className="button button-white button-small" onClick={() => setIsReceiving(true)}>
          Arrived, refund
        </button>
      )}
      <button className="link-button" aria-label={`Refuse ${returnNumber}`} onClick={() => setIsRefusing(true)}>
        Refuse
      </button>
      {isReceiving && <ReceiveReturn orderReturn={orderReturn} onClose={() => setIsReceiving(false)} />}
      {isRefusing && <RefuseWindow orderReturn={orderReturn} onClose={() => setIsRefusing(false)} />}
    </div>
  );
}

/** <dialog> is a part of HTML. The browser keeps the focus inside, and Escape closes it. */
function RefuseWindow({ orderReturn, onClose }) {
  const dialog = useRef(null);
  const refuse = useAdminChange("POST", `/api/admin/returns/${orderReturn.id}/refuse`, () => dialog.current?.close());

  useEffect(() => {
    if (!dialog.current.open) dialog.current.showModal();
  }, []);

  function submit(event) {
    event.preventDefault();
    refuse.mutate({ version: orderReturn.version, answer: new FormData(event.target).get("answer") });
  }

  return (
    <dialog ref={dialog} aria-labelledby="refuse-title" onClose={onClose}>
      <form onSubmit={submit}>
        <h2 id="refuse-title">Refuse {orderReturn.returnNumber}</h2>
        <p className="quiet">
          {orderReturn.productName}, {orderReturn.quantity}
        </p>
        <Field as="textarea" label="Why? The customer reads this" name="answer" rows={3} maxLength={500}
          error={refuse.error?.fieldErrors?.answer} autoFocus />
        <ErrorMessage error={refuse.error} />
        <div className="dialog-buttons">
          <button type="button" className="button button-white" onClick={() => dialog.current.close()}>
            Cancel
          </button>
          <button className="button button-red" disabled={refuse.isPending}>
            Refuse return
          </button>
        </div>
      </form>
    </dialog>
  );
}
