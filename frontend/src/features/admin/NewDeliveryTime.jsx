import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAdminChange } from "./adminHooks.js";
import { CITIES, formatHour, WEEKDAYS } from "./deliveryTexts.js";
import { markSaved, markUnsaved, PanelHead } from "./SidePanel.jsx";

const START_HOURS = Array.from({ length: 16 }, (_, index) => index + 6); // 6 am to 9 pm

/** The form in the side panel. */
export function NewDeliveryTime({ close, onSaved }) {
  const create = useAdminChange("POST", "/api/admin/delivery-times");
  const fieldErrors = create.error?.fieldErrors ?? {};
  const [startHour, setStartHour] = useState(10);

  function submit(event) {
    event.preventDefault();
    const formElement = event.target;
    const form = new FormData(formElement);
    create.mutate(
      {
        city: form.get("city"),
        startHour,
        endHour: Number(form.get("endHour")),
        weekdays: form.getAll("weekdays"),
        maxOrders: Number(form.get("maxOrders")),
      },
      {
        onSuccess: ({ city, time }) => {
          onSaved(`Customers in ${city} can choose ${time} now.`);
          markSaved(formElement);
          close();
        },
      },
    );
  }

  return (
    <>
      <PanelHead title="New delivery time" close={close}>
        <p className="quiet">You can change the number of orders later. For other hours, stop it and create a new one.</p>
      </PanelHead>
      <form className="panel-form" onSubmit={submit} onInput={markUnsaved}>
        <div className="panel-body">
          <div className="panel-box panel-fields">
            <Field label="City" as="select" name="city" error={fieldErrors.city} data-focus>
              {Object.entries(CITIES).map(([city, title]) => (
                <option key={city} value={city}>
                  {title}
                </option>
              ))}
            </Field>
            <Field label="How many orders on each day?" name="maxOrders" type="number" min={1} max={1000}
              error={fieldErrors.maxOrders} />
            <Field label="From" as="select" value={startHour} onChange={(event) => setStartHour(Number(event.target.value))}
              error={fieldErrors.startHour}>
              {START_HOURS.map((hour) => (
                <option key={hour} value={hour}>
                  {formatHour(hour)}
                </option>
              ))}
            </Field>
            {/* key: with another start, the end is 3 hours later again */}
            <Field key={startHour} label="To" as="select" name="endHour" defaultValue={Math.min(startHour + 3, 22)}
              error={fieldErrors.endHour}>
              {START_HOURS.map((hour) => hour + 1).filter((hour) => hour > startHour).map((hour) => (
                <option key={hour} value={hour}>
                  {formatHour(hour)}
                </option>
              ))}
            </Field>
            <fieldset className="weekday-choice">
              <legend>Weekdays</legend>
              {Object.entries(WEEKDAYS).map(([day, title]) => (
                <label key={day}>
                  <input type="checkbox" name="weekdays" value={day} defaultChecked /> {title}
                </label>
              ))}
              {fieldErrors.weekdays && <p className="error-text">{fieldErrors.weekdays}</p>}
            </fieldset>
          </div>
        </div>
        <footer className="panel-foot">
          <ErrorMessage error={create.error} />
          <button type="button" className="button button-white" onClick={close}>
            Cancel
          </button>
          <button className="button" disabled={create.isPending}>
            Create delivery time
          </button>
        </footer>
      </form>
    </>
  );
}
