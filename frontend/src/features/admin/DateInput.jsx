import { useEffect, useId, useRef, useState } from "react";
import { formatDate } from "../../shared/formatters.js";
import { Icon } from "../../shop/Icon.jsx";
import { addMonths, columnOf, daysOf, limitDay, sameDayIn } from "./calendar.js";
import { addDays, today } from "./dashboard/period.js";

const STEPS = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 };

/**
 * A normal date field with our own calendar: <Field as={DateInput} label="First day" name="from" />
 * The date can still be typed, and the form reads it as before.
 * To know the date before the form is sent, use onInput. React does not call onChange for a day from the calendar.
 */
export function DateInput({ min, max, ...inputProps }) {
  const input = useRef(null);
  const calendar = useRef(null);
  const calendarId = useId();
  const [day, setDay] = useState(null); // the day that the keyboard is on. null: the calendar is closed

  function toggle(event) {
    setDay(event.newState === "open" ? limitDay(input.current.value || today(), min, max) : null);
  }

  function choose(chosen) {
    input.current.value = chosen;
    // The form listens to these events, for example to know that something is not saved yet
    input.current.dispatchEvent(new Event("input", { bubbles: true }));
    input.current.dispatchEvent(new Event("change", { bubbles: true }));
    calendar.current.hidePopover();
  }

  return (
    <span className="date-input">
      <input ref={input} type="date" min={min} max={max} {...inputProps} />
      <button type="button" className="date-button" popoverTarget={calendarId} aria-label="Open the calendar">
        <Icon name="calendar" />
      </button>
      <div ref={calendar} id={calendarId} className="calendar" popover="auto" role="group" aria-label="Calendar"
        onToggle={toggle}>
        {day && <Month day={day} chosen={input.current.value} min={min} max={max} onMove={setDay} onChoose={choose} />}
      </div>
    </span>
  );
}

function Month({ day, chosen, min, max, onMove, onChoose }) {
  const days = useRef(null);
  const withKeys = useRef(true); // the arrows for the month keep the focus, the keyboard moves it to the day
  const month = day.slice(0, 7);
  const isAllowed = (other) => limitDay(other, min, max) === other;
  const isFirst = (other) => Boolean(min) && other <= min.slice(0, 7);
  const isLast = (other) => Boolean(max) && other >= max.slice(0, 7);

  useEffect(() => {
    if (withKeys.current) {
      days.current.querySelector('[tabindex="0"]').focus();
    }
    withKeys.current = false;
  }, [day]);

  function move(newDay) {
    onMove(limitDay(newDay, min, max));
  }

  function moveMonth(count) {
    const newMonth = addMonths(month, count);
    // This arrow is switched off now and would lose the focus, so the day gets it
    withKeys.current = count < 0 ? isFirst(newMonth) : isLast(newMonth);
    move(sameDayIn(newMonth, day));
  }

  function handleKey(event) {
    const months = { PageUp: -1, PageDown: 1 }[event.key];
    if (!STEPS[event.key] && !months) {
      return;
    }
    event.preventDefault(); // the page must not scroll
    withKeys.current = true;
    move(months ? sameDayIn(addMonths(month, months), day) : addDays(day, STEPS[event.key]));
  }

  return (
    <>
      <div className="calendar-head">
        <button type="button" aria-label="Month before" disabled={isFirst(month)} onClick={() => moveMonth(-1)}>
          <Icon name="down" />
        </button>
        <strong role="status">
          {new Date(day).toLocaleDateString("en-GB", { month: "long", year: "numeric", timeZone: "UTC" })}
        </strong>
        <button type="button" aria-label="Next month" disabled={isLast(month)} onClick={() => moveMonth(1)}>
          <Icon name="down" />
        </button>
      </div>
      <div ref={days} className="calendar-days" onKeyDown={handleKey}>
        {["Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"].map((name) => (
          <span key={name} aria-hidden="true">
            {name}
          </span>
        ))}
        {daysOf(month).map((other, index) => (
          <button key={other} type="button" style={index === 0 ? { gridColumn: columnOf(other) } : undefined}
            aria-label={formatDate(other)} aria-pressed={other === chosen}
            aria-current={other === today() ? "date" : undefined} tabIndex={other === day ? 0 : -1}
            disabled={!isAllowed(other)} onClick={() => onChoose(other)}>
            {index + 1}
          </button>
        ))}
      </div>
    </>
  );
}
