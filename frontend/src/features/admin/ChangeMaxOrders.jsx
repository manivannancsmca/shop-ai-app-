import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAdminChange } from "./adminHooks.js";
import { formatWeekdays } from "./deliveryTexts.js";
import { markSaved, markUnsaved, PanelHead } from "./SidePanel.jsx";

/** The form in the side panel: how many orders our team can bring at this time on each day. */
export function ChangeMaxOrders({ deliveryTime, close, onSaved }) {
  const { id, city, time, weekdays, maxOrders, version } = deliveryTime;
  const save = useAdminChange("PUT", `/api/admin/delivery-times/${id}`);

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    save.mutate(
      { maxOrders: Number(new FormData(form).get("maxOrders")), version },
      {
        onSuccess: (changed) => {
          onSaved(`${city}, ${time}: ${changed.maxOrders} orders on each day.`);
          markSaved(form);
          close();
        },
      },
    );
  }

  return (
    <>
      <PanelHead title={`${city}, ${time}`} close={close}>
        <p className="quiet">{formatWeekdays(weekdays)}</p>
      </PanelHead>
      <form className="panel-form" onSubmit={submit} onInput={markUnsaved}>
        <div className="panel-body">
          <div className="panel-box">
            <Field label="How many orders on each day?" name="maxOrders" type="number" min={1} max={1000}
              defaultValue={maxOrders} error={save.error?.fieldErrors?.maxOrders} data-focus />
            <p className="quiet">Orders that customers already placed stay, also with a lower number.</p>
          </div>
        </div>
        <footer className="panel-foot">
          <ErrorMessage error={save.error} />
          <button type="button" className="button button-white" onClick={close}>
            Cancel
          </button>
          <button className="button" disabled={save.isPending}>
            Save
          </button>
        </footer>
      </form>
    </>
  );
}
