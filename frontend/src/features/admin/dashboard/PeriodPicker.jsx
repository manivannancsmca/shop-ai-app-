import { useState } from "react";
import { useSearchParams } from "react-router";
import { Field } from "../../../shared/Field.jsx";
import { Button } from "../../../shop/Button.jsx";
import { limitDay } from "../calendar.js";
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
        <OwnDays key={period.from + period.to} period={period}
          onChoose={(from, to) => setParams({ period: "OWN", from, to })} />
      )}
    </div>
  );
}

function OwnDays({ period, onChoose }) {
  const [from, setFrom] = useState(period.from);

  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    onChoose(form.get("from"), form.get("to"));
  }

  return (
    <form onSubmit={submit}>
      <Field label="First day" name="from" as={DateInput} defaultValue={period.from} max={today()}
        onInput={(event) => setFrom(event.target.value)} />
      <Field label="Last day" name="to" as={DateInput} defaultValue={period.to} min={limitDay(from, undefined, today())}
        max={today()} />
      <Button variant="white">Show</Button>
    </form>
  );
}
