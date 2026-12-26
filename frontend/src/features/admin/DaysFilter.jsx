import { useState } from "react";
import { today } from "./dashboard/period.js";
import { DateInput } from "./DateInput.jsx";
import { findChoice, listDays, OWN_DAYS } from "./listDays.js";

/**
 * The date filter of a list. The days are in the address, so the back button works.
 * @param {{title: string, isComing?: boolean, address: object}} props title: which date it is, for example "Placed"
 */
export function DaysFilter({ title, isComing, address }) {
  const { from = "", to = "" } = address.options;
  const choices = listDays(today(), isComing);
  const [isOwn, setIsOwn] = useState(false); // "Choose the days" is open, but there are no days yet
  const chosen = isOwn ? OWN_DAYS : findChoice(choices, from, to);

  function choose(event) {
    const choice = choices.find(([name]) => name === event.target.value);
    setIsOwn(!choice);
    if (choice) address.change({ from: choice[2], to: choice[3] });
  }

  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    setIsOwn(false);
    address.change({ from: form.get("from"), to: form.get("to") });
  }

  return (
    <div className="days-filter">
      <label className="list-select">
        {title}
        <select value={chosen} onChange={choose}>
          {choices.map(([name, text]) => (
            <option key={name} value={name}>
              {text}
            </option>
          ))}
          <option value={OWN_DAYS}>Choose the days</option>
        </select>
      </label>
      {chosen === OWN_DAYS && (
        // One of the days can stay empty, for example everything since the first of December
        <form key={from + to} onSubmit={submit}>
          <DateInput name="from" aria-label="First day" defaultValue={from} />
          <span aria-hidden="true">to</span>
          <DateInput name="to" aria-label="Last day" defaultValue={to} />
          <button className="button button-white button-small">Show</button>
        </form>
      )}
    </div>
  );
}
