import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAdminChange } from "./adminHooks.js";
import { ReservedOrders } from "./ReservedOrders.jsx";
import { markSaved, markUnsaved, PanelHead } from "./SidePanel.jsx";
import { StockLevel } from "./StockLevel.jsx";
import { REASONS } from "./stockTexts.js";

/** The side panel of a product: add items, or remove some, and see which orders hold the reserved ones. */
export function ChangeStock({ item, close, onSaved }) {
  const [number, setNumber] = useState(""); // a text, because the admin can be in the middle of typing "-2"
  const change = Number(number);
  const save = useAdminChange("POST", `/api/admin/stock/${item.productId}/adjustments`, () => onSaved(change));

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    const closePanel = () => {
      markSaved(form);
      close();
    };
    save.mutate({ change, reason: new FormData(form).get("reason") }, { onSuccess: closePanel });
  }

  return (
    <>
      <PanelHead title={item.name} close={close}>
        <p className="quiet">
          {item.sku} <StockLevel available={item.available} />
        </p>
      </PanelHead>
      <form className="panel-form" onSubmit={submit} onInput={markUnsaved}>
        <div className="panel-body">
          <dl className="stock-numbers">
            <div>
              <dt>Available</dt>
              <dd>{item.available}</dd>
            </div>
            <div>
              <dt>Reserved</dt>
              <dd>{item.reserved}</dd>
            </div>
            <div className="after">
              <dt>After this change</dt>
              <dd>{item.available + change}</dd>
            </div>
          </dl>
          <div className="panel-box">
            <Field label="Add items, or remove with a minus" type="number" step="1" min={-item.available} max="100000"
              placeholder="10 or -2" value={number} onChange={(event) => setNumber(event.target.value)} data-focus />
            <Field as="select" label="Reason" name="reason">
              {Object.entries(REASONS).map(([reason, title]) => (
                <option key={reason} value={reason}>
                  {title}
                </option>
              ))}
            </Field>
          </div>
          {item.reserved > 0 && <ReservedOrders productId={item.productId} />}
        </div>
        <footer className="panel-foot">
          <ErrorMessage error={save.error} />
          <button type="button" className="button button-white" onClick={close}>
            Cancel
          </button>
          <button className="button" disabled={save.isPending || change === 0}>
            Save change
          </button>
        </footer>
      </form>
    </>
  );
}
