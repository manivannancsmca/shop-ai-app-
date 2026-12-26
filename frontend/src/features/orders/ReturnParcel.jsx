import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { Button } from "../../shop/Button.jsx";
import { useSendReturn } from "./orderHooks.js";

/** For an accepted return: the customer tells us the courier and the tracking number, and can correct them. */
export function ReturnParcel({ orderReturn }) {
  const { courier, trackingNumber } = orderReturn;
  const [isFormOpen, setIsFormOpen] = useState(false);
  const send = useSendReturn(orderReturn, () => setIsFormOpen(false));
  const fieldErrors = send.error?.fieldErrors ?? {};

  function submit(event) {
    event.preventDefault();
    send.mutate(Object.fromEntries(new FormData(event.target)));
  }

  if (!isFormOpen) {
    return (
      <>
        {trackingNumber && (
          <p>
            Your parcel is on its way with {courier}. Tracking number: <strong>{trackingNumber}</strong>
          </p>
        )}
        <p>
          <button className="link-button" onClick={() => setIsFormOpen(true)}>
            {trackingNumber ? "Correct the tracking number" : "I sent the parcel"}
          </button>
        </p>
      </>
    );
  }
  return (
    <form className="review-form" onSubmit={submit}>
      <Field label="Courier" name="courier" maxLength={50} placeholder="Blue Dart" defaultValue={courier ?? ""}
        error={fieldErrors.courier} />
      <Field label="Tracking number" name="trackingNumber" maxLength={50} autoComplete="off"
        defaultValue={trackingNumber ?? ""} error={fieldErrors.trackingNumber} />
      {!trackingNumber && <p className="quiet">After this you cannot cancel the return any more.</p>}
      <ErrorMessage error={send.error} />
      <Button disabled={send.isPending}>Save</Button>{" "}
      <button type="button" className="link-button" onClick={() => setIsFormOpen(false)}>
        Close
      </button>
    </form>
  );
}
