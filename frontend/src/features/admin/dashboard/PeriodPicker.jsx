import { useSearchParams } from "react-router";
import { Field } from "../../../shared/Field.jsx";
import { Button } from "../../../shop/Button.jsx";
import { DateInput } from "../DateInput.jsx";
import { PERIOD_TITLES, today } from "./period.js";

/** The chosen days are in the address, so the back button works. */
export function PeriodPicker({ period }) {
  const [, setParams] = useSearchParams();

  function choose(event) {
    const name = event.target.value;
    // "Choose the days" starts with the days that we see now
    setParams(name === "OWN" ? { period: name, from: period.from, to: period.to } : { period: name });
  }

  function chooseDays(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    setParams({ period: "OWN", from: form.get("from"), to: form.get("to") });
  }

  return (
    <div className="period-picker">
      <Field as="select" label="Period" value={period.name} onChange={choose}>
        {Object.entries(PERIOD_TITLES).map(([name, title]) => (
          <option key={name} value={name}>
            {title}
          </option>
        ))}
      </Field>
      {period.name === "OWN" && (
        <form key={period.from + period.to} onSubmit={chooseDays}>
          <Field label="First day" name="from" as={DateInput} defaultValue={period.from} max={today()} />
          <Field label="Last day" name="to" as={DateInput} defaultValue={period.to} max={today()} />
          <Button variant="white">Show</Button>
        </form>
      )}
    </div>
  );
}
