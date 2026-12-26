import { useEffect, useRef } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { useAdminChange } from "./adminHooks.js";

/** The parcel is here. The admin writes how many pieces are damaged, and then the refund starts. */
export function ReceiveReturn({ orderReturn, onClose }) {
  const dialog = useRef(null);
  const { id, version, returnNumber, productName, quantity, refundAmount, currency } = orderReturn;
  const receive = useAdminChange("POST", `/api/admin/returns/${id}/receive`, () => dialog.current?.close());

  useEffect(() => {
    if (!dialog.current.open) dialog.current.showModal();
  }, []);

  function submit(event) {
    event.preventDefault();
    receive.mutate({ version, damagedQuantity: Number(new FormData(event.target).get("damagedQuantity")) });
  }

  return (
    <dialog ref={dialog} aria-labelledby="receive-title" onClose={onClose}>
      <form onSubmit={submit}>
        <h2 id="receive-title">{returnNumber} arrived</h2>
        <p className="quiet">
          {productName}, {quantity}
        </p>
        <Field label="How many pieces are damaged?" name="damagedQuantity" type="number" min={0} max={quantity}
          defaultValue={0} error={receive.error?.fieldErrors?.damagedQuantity} autoFocus />
        <p className="quiet">
          Damaged pieces do not go back into the stock. The customer gets {formatPrice(refundAmount, currency)} in any case.
        </p>
        <ErrorMessage error={receive.error} />
        <div className="dialog-buttons">
          <button type="button" className="button button-white" onClick={() => dialog.current.close()}>
            Cancel
          </button>
          <button className="button" disabled={receive.isPending}>
            Refund
          </button>
        </div>
      </form>
    </dialog>
  );
}
